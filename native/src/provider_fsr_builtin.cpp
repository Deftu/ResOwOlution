#include "provider_fsr.h"

#include <algorithm>
#include <cstdio>
#include <cstring>
#include <mutex>
#include <vector>

#include <FidelityFX/host/ffx_fsr2.h>
#include <FidelityFX/host/ffx_fsr3upscaler.h>
#include <FidelityFX/host/backends/vk/ffx_vk.h>
#include <ffx_resowolution.h>

namespace resowolution {

namespace {

std::mutex& messageMutex() {
    static std::mutex mutex;
    return mutex;
}

std::string& lastMessage() {
    static std::string message;
    return message;
}

// wchar_t is UTF-16 on Windows and UTF-32 on Linux; SDK messages are ASCII, so others are replaced.
void onMessage(FfxMsgType type, const wchar_t* message) {
    if (type != FFX_MESSAGE_TYPE_ERROR || message == nullptr) {
        return;
    }
    std::string text;
    for (const wchar_t* c = message; *c != L'\0'; ++c) {
        text += (*c > 0 && *c < 0x80) ? static_cast<char>(*c) : '?';
    }
    std::lock_guard<std::mutex> lock(messageMutex());
    lastMessage() = std::move(text);
}

std::string describeFailure(const char* what, FfxErrorCode code) {
    char hex[16];
    std::snprintf(hex, sizeof(hex), "0x%08x", static_cast<unsigned>(code));
    std::string error = std::string(what) + " failed with FidelityFX error " + hex;
    std::lock_guard<std::mutex> lock(messageMutex());
    if (!lastMessage().empty()) {
        error += ": " + lastMessage();
        lastMessage().clear();
    }
    return error;
}

FfxResource describeImage(const ImageRef& image, const wchar_t* name, VkImageUsageFlags usage, FfxResourceStates state) {
    VkImageCreateInfo info{};
    info.sType = VK_STRUCTURE_TYPE_IMAGE_CREATE_INFO;
    info.imageType = VK_IMAGE_TYPE_2D;
    info.format = image.format;
    info.extent = {image.width, image.height, 1};
    info.mipLevels = 1;
    info.arrayLayers = 1;
    info.samples = VK_SAMPLE_COUNT_1_BIT;
    info.tiling = VK_IMAGE_TILING_OPTIMAL;
    info.usage = usage;
    info.initialLayout = VK_IMAGE_LAYOUT_GENERAL;
    FfxResourceDescription description = ffxGetImageResourceDescriptionVK(image.image, info, FFX_RESOURCE_USAGE_READ_ONLY);
    return ffxGetResourceVK(reinterpret_cast<void*>(image.image), description, name, state);
}

bool checkImage(const ImageRef& image, const char* name, std::string& error) {
    if (image.width == 0 || image.height == 0) {
        error = std::string("AMD FSR got no ") + name + " image";
        return false;
    }
    if (ffxGetSurfaceFormatVK(image.format) == FFX_SURFACE_FORMAT_UNKNOWN) {
        error = std::string("AMD FSR can't read the ") + name + " image format " + std::to_string(static_cast<int>(image.format));
        return false;
    }
    return true;
}

std::string builtinVersionName(int major, int minor, int patch) {
    return std::to_string(major) + "." + std::to_string(minor) + "." + std::to_string(patch) + " (built-in)";
}

template <typename Dispatch>
int fillDispatch(const EvaluateDesc& desc, Dispatch& dispatch, std::string& error) {
    const ImageRef& color = desc.images[RESOWOLUTION_IMAGE_COLOR];
    const ImageRef& depth = desc.images[RESOWOLUTION_IMAGE_DEPTH];
    const ImageRef& output = desc.images[RESOWOLUTION_IMAGE_OUTPUT];
    const ImageRef& motion = desc.images[RESOWOLUTION_IMAGE_MOTION];
    if (!checkImage(color, "color", error) || !checkImage(depth, "depth", error) || !checkImage(output, "output", error) ||
        !checkImage(motion, "motion vector", error)) {
        return RESOWOLUTION_RESULT_INVALID_ARGUMENT;
    }

    const ImageRef& reactive = desc.reactiveMask;
    const bool hasReactive = reactive.image != VK_NULL_HANDLE;
    if (hasReactive && !checkImage(reactive, "reactive mask", error)) {
        return RESOWOLUTION_RESULT_INVALID_ARGUMENT;
    }

    const float* params = desc.params;
    float sharpness = std::clamp(params[RESOWOLUTION_PARAM_SHARPNESS], 0.0f, 1.0f);

    dispatch.commandList = ffxGetCommandListVK(desc.commandBuffer);
    dispatch.color = describeImage(color, L"color", VK_IMAGE_USAGE_SAMPLED_BIT, FFX_RESOURCE_STATE_GENERIC_READ);
    dispatch.depth = describeImage(depth, L"depth", VK_IMAGE_USAGE_SAMPLED_BIT, FFX_RESOURCE_STATE_GENERIC_READ);
    dispatch.motionVectors = describeImage(motion, L"motion vectors", VK_IMAGE_USAGE_SAMPLED_BIT, FFX_RESOURCE_STATE_GENERIC_READ);
    dispatch.output = describeImage(output, L"output", VK_IMAGE_USAGE_STORAGE_BIT, FFX_RESOURCE_STATE_UNORDERED_ACCESS);
    if (hasReactive) {
        dispatch.reactive = describeImage(reactive, L"reactive mask", VK_IMAGE_USAGE_SAMPLED_BIT, FFX_RESOURCE_STATE_GENERIC_READ);
    }
    dispatch.jitterOffset.x = params[RESOWOLUTION_PARAM_JITTER_X];
    dispatch.jitterOffset.y = params[RESOWOLUTION_PARAM_JITTER_Y];
    dispatch.motionVectorScale.x = -1.0f;
    dispatch.motionVectorScale.y = -1.0f;
    dispatch.renderSize.width = color.width;
    dispatch.renderSize.height = color.height;
    dispatch.enableSharpening = sharpness > 0.0f;
    dispatch.sharpness = sharpness;
    dispatch.frameTimeDelta = params[RESOWOLUTION_PARAM_FRAME_TIME_MS];
    dispatch.preExposure = 1.0f;
    dispatch.reset = desc.reset;
    dispatch.cameraNear = params[RESOWOLUTION_PARAM_NEAR];
    dispatch.cameraFar = params[RESOWOLUTION_PARAM_FAR];
    dispatch.cameraFovAngleVertical = params[RESOWOLUTION_PARAM_FOV_Y];
    dispatch.viewSpaceToMetersFactor = 1.0f;
    return RESOWOLUTION_RESULT_OK;
}

class Fsr2BuiltinContext final : public ProviderContext {
public:
    Fsr2BuiltinContext() : version(builtinVersionName(FFX_FSR2_VERSION_MAJOR, FFX_FSR2_VERSION_MINOR, FFX_FSR2_VERSION_PATCH)) {}

    ~Fsr2BuiltinContext() override {
        if (created) {
            ffxFsr2ContextDestroy(&context);
        }
    }

    const char* versionName() const override {
        return version.c_str();
    }

    int evaluate(const EvaluateDesc& desc, std::string& error) override {
        FfxFsr2DispatchDescription dispatch{};
        int filled = fillDispatch(desc, dispatch, error);
        if (filled != RESOWOLUTION_RESULT_OK) {
            return filled;
        }
        FfxErrorCode result = ffxFsr2ContextDispatch(&context, &dispatch);
        if (result != FFX_OK) {
            error = describeFailure("AMD FSR dispatch", result);
            return RESOWOLUTION_RESULT_PROVIDER_ERROR;
        }
        return RESOWOLUTION_RESULT_OK;
    }

    std::vector<unsigned char> scratch;
    FfxFsr2Context context{};
    bool created = false;

private:
    std::string version;
};

class FsrBuiltinContext final : public ProviderContext {
public:
    FsrBuiltinContext()
        : version(builtinVersionName(FFX_FSR3UPSCALER_VERSION_MAJOR, FFX_FSR3UPSCALER_VERSION_MINOR, FFX_FSR3UPSCALER_VERSION_PATCH)) {}

    ~FsrBuiltinContext() override {
        for (uint32_t i = 0; i < sharedCount; ++i) {
            backend.fpDestroyResource(&backend, shared[i], 0);
        }
        if (created) {
            ffxFsr3UpscalerContextDestroy(&context);
        }
    }

    const char* versionName() const override {
        return version.c_str();
    }

    int evaluate(const EvaluateDesc& desc, std::string& error) override {
        FfxFsr3UpscalerDispatchDescription dispatch{};
        int filled = fillDispatch(desc, dispatch, error);
        if (filled != RESOWOLUTION_RESULT_OK) {
            return filled;
        }
        dispatch.upscaleSize.width = desc.images[RESOWOLUTION_IMAGE_OUTPUT].width;
        dispatch.upscaleSize.height = desc.images[RESOWOLUTION_IMAGE_OUTPUT].height;
        dispatch.dilatedDepth = backend.fpGetResource(&backend, shared[0]);
        dispatch.dilatedMotionVectors = backend.fpGetResource(&backend, shared[1]);
        dispatch.reconstructedPrevNearestDepth = backend.fpGetResource(&backend, shared[2]);

        FfxErrorCode result = ffxFsr3UpscalerContextDispatch(&context, &dispatch);
        if (result != FFX_OK) {
            error = describeFailure("AMD FSR dispatch", result);
            return RESOWOLUTION_RESULT_PROVIDER_ERROR;
        }
        return RESOWOLUTION_RESULT_OK;
    }

    // The SDK leaves these three textures to the caller.
    bool createSharedResources(std::string& error) {
        FfxFsr3UpscalerSharedResourceDescriptions descriptions{};
        FfxErrorCode result = ffxFsr3UpscalerGetSharedResourceDescriptions(&context, &descriptions);
        if (result != FFX_OK) {
            error = describeFailure("AMD FSR shared resource setup", result);
            return false;
        }
        const FfxCreateResourceDescription* wanted[] = {
            &descriptions.dilatedDepth, &descriptions.dilatedMotionVectors, &descriptions.reconstructedPrevNearestDepth};
        for (const FfxCreateResourceDescription* description : wanted) {
            // The upscaler is the backend's first effect context.
            result = backend.fpCreateResource(&backend, description, 0, &shared[sharedCount]);
            if (result != FFX_OK) {
                error = describeFailure("AMD FSR shared resource creation", result);
                return false;
            }
            ++sharedCount;
        }
        return true;
    }

    std::vector<unsigned char> scratch;
    FfxFsr3UpscalerContext context{};
    FfxInterface backend{};
    FfxResourceInternal shared[3]{};
    uint32_t sharedCount = 0;
    bool created = false;

private:
    std::string version;
};

}

bool fsrBuiltinSelected(const char* backendSetting) {
#ifdef _WIN32
    return backendSetting != nullptr && std::strcmp(backendSetting, "builtin") == 0;
#else
    (void)backendSetting;
    return true;
#endif
}

const char* fsrBuiltinVariantError(int32_t variant) {
    switch (variant) {
    case RESOWOLUTION_FSR_VERSION_AUTO:
    case RESOWOLUTION_FSR_VERSION_3_1:
    case RESOWOLUTION_FSR_VERSION_2_3:
        return nullptr;
    case RESOWOLUTION_FSR_VERSION_4:
        return "FSR 4 needs AMD's FSR runtime, which is only on Windows";
    default:
        return "Unknown FSR version";
    }
}

static_assert(FFX_FSR2_ENABLE_HIGH_DYNAMIC_RANGE == FFX_FSR3UPSCALER_ENABLE_HIGH_DYNAMIC_RANGE &&
        FFX_FSR2_ENABLE_DEPTH_INVERTED == FFX_FSR3UPSCALER_ENABLE_DEPTH_INVERTED &&
        FFX_FSR2_ENABLE_AUTO_EXPOSURE == FFX_FSR3UPSCALER_ENABLE_AUTO_EXPOSURE,
    "fsrBuiltinContextFlags serves both FSR 2 and FSR 3.1");

uint32_t fsrBuiltinContextFlags(int32_t flags) {
    uint32_t result = 0;
    if ((flags & RESOWOLUTION_FLAG_HDR) != 0) {
        result |= FFX_FSR3UPSCALER_ENABLE_HIGH_DYNAMIC_RANGE;
    }
    if ((flags & RESOWOLUTION_FLAG_DEPTH_INVERTED) != 0) {
        result |= FFX_FSR3UPSCALER_ENABLE_DEPTH_INVERTED;
    }
    if ((flags & RESOWOLUTION_FLAG_AUTO_EXPOSURE) != 0) {
        result |= FFX_FSR3UPSCALER_ENABLE_AUTO_EXPOSURE;
    }
    return result;
}

std::unique_ptr<ProviderContext> fsrBuiltinCreate(const ContextDesc& desc, std::string& error) {
    if (const char* variantError = fsrBuiltinVariantError(desc.variant)) {
        error = variantError;
        return nullptr;
    }

    const VulkanHandles& vulkan = desc.vulkan;
    PFN_vkGetDeviceProcAddr getDeviceProcAddr = vulkan.getDeviceProcAddr != nullptr
        ? vulkan.getDeviceProcAddr
        : reinterpret_cast<PFN_vkGetDeviceProcAddr>(vulkan.getInstanceProcAddr(vulkan.instance, "vkGetDeviceProcAddr"));
    if (getDeviceProcAddr == nullptr) {
        error = "AMD FSR couldn't resolve vkGetDeviceProcAddr";
        return nullptr;
    }

    // The SDK's Vulkan backend keeps the device and these function pointers in globals.
    static std::mutex createMutex;
    std::lock_guard<std::mutex> lock(createMutex);
    if (!resowolutionFfxLoadFunctions(vulkan.instance, vulkan.getInstanceProcAddr)) {
        error = "AMD FSR couldn't resolve Vulkan device query functions";
        return nullptr;
    }

    VkDeviceContext deviceContext{};
    deviceContext.vkDevice = vulkan.device;
    deviceContext.vkPhysicalDevice = vulkan.physicalDevice;
    deviceContext.vkDeviceProcAddr = getDeviceProcAddr;

    if (desc.variant == RESOWOLUTION_FSR_VERSION_2_3) {
        auto context = std::make_unique<Fsr2BuiltinContext>();
        FfxFsr2ContextDescription create{};
        size_t scratchSize = ffxGetScratchMemorySizeVK(vulkan.physicalDevice, FFX_FSR2_CONTEXT_COUNT);
        context->scratch.resize(scratchSize);
        FfxErrorCode result = ffxGetInterfaceVK(&create.backendInterface, ffxGetDeviceVK(&deviceContext), context->scratch.data(),
            scratchSize, FFX_FSR2_CONTEXT_COUNT);
        if (result != FFX_OK) {
            error = describeFailure("AMD FSR backend setup", result);
            return nullptr;
        }
        create.flags = fsrBuiltinContextFlags(desc.flags);
        create.maxRenderSize.width = desc.maxRenderWidth;
        create.maxRenderSize.height = desc.maxRenderHeight;
        create.displaySize.width = desc.displayWidth;
        create.displaySize.height = desc.displayHeight;
        create.fpMessage = onMessage;
        result = ffxFsr2ContextCreate(&context->context, &create);
        if (result != FFX_OK) {
            error = describeFailure("AMD FSR context creation", result);
            return nullptr;
        }
        context->created = true;
        return context;
    }

    auto context = std::make_unique<FsrBuiltinContext>();
    FfxFsr3UpscalerContextDescription create{};
    size_t scratchSize = ffxGetScratchMemorySizeVK(vulkan.physicalDevice, FFX_FSR3UPSCALER_CONTEXT_COUNT);
    context->scratch.resize(scratchSize);
    FfxErrorCode result = ffxGetInterfaceVK(&create.backendInterface, ffxGetDeviceVK(&deviceContext), context->scratch.data(), scratchSize,
        FFX_FSR3UPSCALER_CONTEXT_COUNT);
    if (result != FFX_OK) {
        error = describeFailure("AMD FSR backend setup", result);
        return nullptr;
    }

    create.flags = fsrBuiltinContextFlags(desc.flags);
    create.maxRenderSize.width = desc.maxRenderWidth;
    create.maxRenderSize.height = desc.maxRenderHeight;
    create.maxUpscaleSize.width = desc.displayWidth;
    create.maxUpscaleSize.height = desc.displayHeight;
    create.fpMessage = onMessage;
    result = ffxFsr3UpscalerContextCreate(&context->context, &create);
    if (result != FFX_OK) {
        error = describeFailure("AMD FSR context creation", result);
        return nullptr;
    }
    context->created = true;
    context->backend = create.backendInterface;
    if (!context->createSharedResources(error)) {
        return nullptr;
    }
    return context;
}

}
