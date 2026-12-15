#include "provider_fsr.h"

#include <algorithm>
#include <cstdlib>
#include <cstring>
#include <mutex>

#ifdef _WIN32
#include <windows.h>

#include <ffx_api.h>
#include <ffx_api_loader.h>
#include <ffx_api_types.h>
#include <ffx_upscale.h>
#include <vk/ffx_api_vk.h>
#endif

namespace resowolution {

namespace {

#ifdef _WIN32

constexpr const wchar_t* LOADER_DLL = L"amd_fidelityfx_loader_vk.dll";
constexpr const wchar_t* UPSCALER_DLL = L"amd_fidelityfx_upscaler_vk.dll";

std::mutex& stateMutex() {
    static std::mutex mutex;
    return mutex;
}

std::string& lastMessage() {
    static std::string message;
    return message;
}

void onMessage(uint32_t type, const wchar_t* message) {
    if (type != FFX_API_MESSAGE_TYPE_ERROR || message == nullptr) {
        return;
    }

    int size = WideCharToMultiByte(CP_UTF8, 0, message, -1, nullptr, 0, nullptr, nullptr);
    if (size <= 1) {
        return;
    }

    std::string text(static_cast<size_t>(size - 1), '\0');
    WideCharToMultiByte(CP_UTF8, 0, message, -1, text.data(), size, nullptr, nullptr);
    std::lock_guard<std::mutex> lock(stateMutex());
    lastMessage() = std::move(text);
}

std::string takeLastMessage() {
    std::lock_guard<std::mutex> lock(stateMutex());
    std::string message = std::move(lastMessage());
    lastMessage().clear();
    return message;
}

std::string describeFailure(const char* what, ffxReturnCode_t code) {
    std::string error = std::string(what) + " failed with FidelityFX error " + std::to_string(code);
    std::string detail = takeLastMessage();
    if (!detail.empty()) {
        error += ": " + detail;
    }

    return error;
}

std::filesystem::path fsrRuntimeDirectory() {
    const std::filesystem::path& root = runtimeDirectory();
    return root.empty() ? std::filesystem::path() : root / "fsr";
}

HMODULE loadByFullPath(const std::filesystem::path& path, std::string& error) {
    std::error_code ec;
    if (!std::filesystem::is_regular_file(path, ec)) {
        error = "AMD FSR runtime file is missing: " + path.u8string();
        return nullptr;
    }

    HMODULE module = LoadLibraryExW(path.c_str(), nullptr, LOAD_LIBRARY_SEARCH_DLL_LOAD_DIR | LOAD_LIBRARY_SEARCH_DEFAULT_DIRS);
    if (module == nullptr) {
        error = "Couldn't load " + path.u8string() + " (Windows error " + std::to_string(GetLastError()) + ")";
    }

    return module;
}

const ffxFunctions* loadFunctions(std::string& error) {
    static ffxFunctions functions{};
    static bool loaded = false;

    std::lock_guard<std::mutex> lock(stateMutex());
    if (loaded) {
        return &functions;
    }

    std::filesystem::path directory = fsrRuntimeDirectory();
    if (directory.empty()) {
        error = "AMD FSR runtime directory has not been set";
        return nullptr;
    }

    if (loadByFullPath(directory / UPSCALER_DLL, error) == nullptr) {
        return nullptr;
    }

    HMODULE loader = loadByFullPath(directory / LOADER_DLL, error);
    if (loader == nullptr) {
        return nullptr;
    }

    ffxFunctions candidate{};
    ffxLoadFunctions(&candidate, loader);
    if (candidate.CreateContext == nullptr || candidate.DestroyContext == nullptr || candidate.Configure == nullptr ||
        candidate.Query == nullptr || candidate.Dispatch == nullptr) {
        error = "AMD FSR loader is missing exports: " + (directory / LOADER_DLL).u8string();
        return nullptr;
    }

    functions = candidate;
    loaded = true;
    return &functions;
}

PFN_vkGetDeviceProcAddr resolveGetDeviceProcAddr(const VulkanHandles& vulkan) {
    if (vulkan.getDeviceProcAddr != nullptr) {
        return vulkan.getDeviceProcAddr;
    }

    return reinterpret_cast<PFN_vkGetDeviceProcAddr>(vulkan.getInstanceProcAddr(vulkan.instance, "vkGetDeviceProcAddr"));
}

VkDeviceContext makeDeviceContext(const VulkanHandles& vulkan, PFN_vkGetDeviceProcAddr getDeviceProcAddr) {
    VkDeviceContext context{};
    context.vkDevice = vulkan.device;
    context.vkPhysicalDevice = vulkan.physicalDevice;
    context.vkDeviceProcAddr = getDeviceProcAddr;
    return context;
}

FfxApiResource describeImage(const ImageRef& image, VkImageUsageFlags usage, uint32_t state) {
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

    void* handle = reinterpret_cast<void*>(image.image);
    return ffxApiGetResourceVK(handle, ffxApiGetImageResourceDescriptionVK(image.image, info, FFX_API_RESOURCE_USAGE_READ_ONLY), state);
}

bool checkImage(const ImageRef& image, const char* name, std::string& error) {
    if (image.width == 0 || image.height == 0) {
        error = std::string("AMD FSR got no ") + name + " image";
        return false;
    }

    if (ffxApiGetSurfaceFormatVK(image.format) == FFX_API_SURFACE_FORMAT_UNKNOWN) {
        error = std::string("AMD FSR can't read the ") + name + " image format " + std::to_string(static_cast<int>(image.format));
        return false;
    }

    return true;
}

class FsrContext final : public ProviderContext {
public:
    FsrContext(const ffxFunctions* ffx, ffxContext context) : ffx(ffx), context(context) {
        ffxQueryGetProviderVersion query{};
        query.header.type = FFX_API_QUERY_DESC_TYPE_GET_PROVIDER_VERSION;
        if (ffx->Query(&this->context, &query.header) == FFX_API_RETURN_OK && query.versionName != nullptr) {
            version = query.versionName;
        }
    }

    const char* versionName() const override {
        return version.empty() ? nullptr : version.c_str();
    }

    ~FsrContext() override {
        if (context != nullptr) {
            ffx->DestroyContext(&context, nullptr);
        }
    }

    int evaluate(const EvaluateDesc& desc, std::string& error) override {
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

        ffxDispatchDescUpscale dispatch{};
        dispatch.header.type = FFX_API_DISPATCH_DESC_TYPE_UPSCALE;
        dispatch.commandList = reinterpret_cast<void*>(desc.commandBuffer);
        dispatch.color = describeImage(color, VK_IMAGE_USAGE_SAMPLED_BIT, FFX_API_RESOURCE_STATE_GENERIC_READ);
        dispatch.depth = describeImage(depth, VK_IMAGE_USAGE_SAMPLED_BIT, FFX_API_RESOURCE_STATE_GENERIC_READ);
        dispatch.motionVectors = describeImage(motion, VK_IMAGE_USAGE_SAMPLED_BIT, FFX_API_RESOURCE_STATE_GENERIC_READ);
        dispatch.output = describeImage(output, VK_IMAGE_USAGE_STORAGE_BIT, FFX_API_RESOURCE_STATE_UNORDERED_ACCESS);
        if (hasReactive) {
            dispatch.reactive = describeImage(reactive, VK_IMAGE_USAGE_SAMPLED_BIT, FFX_API_RESOURCE_STATE_GENERIC_READ);
        }
        dispatch.jitterOffset.x = params[RESOWOLUTION_PARAM_JITTER_X];
        dispatch.jitterOffset.y = params[RESOWOLUTION_PARAM_JITTER_Y];
        dispatch.motionVectorScale.x = -1.0f;
        dispatch.motionVectorScale.y = -1.0f;
        dispatch.renderSize.width = color.width;
        dispatch.renderSize.height = color.height;
        dispatch.upscaleSize.width = output.width;
        dispatch.upscaleSize.height = output.height;
        dispatch.enableSharpening = sharpness > 0.0f;
        dispatch.sharpness = sharpness;
        dispatch.frameTimeDelta = params[RESOWOLUTION_PARAM_FRAME_TIME_MS];
        dispatch.preExposure = 1.0f;
        dispatch.reset = desc.reset;
        dispatch.cameraNear = params[RESOWOLUTION_PARAM_NEAR];
        dispatch.cameraFar = params[RESOWOLUTION_PARAM_FAR];
        dispatch.cameraFovAngleVertical = params[RESOWOLUTION_PARAM_FOV_Y];
        dispatch.viewSpaceToMetersFactor = 1.0f;
        dispatch.flags = 0;

        ffxReturnCode_t result = ffx->Dispatch(&context, &dispatch.header);
        if (result != FFX_API_RETURN_OK) {
            error = describeFailure("AMD FSR dispatch", result);
            return RESOWOLUTION_RESULT_PROVIDER_ERROR;
        }

        return RESOWOLUTION_RESULT_OK;
    }

private:
    const ffxFunctions* ffx;
    ffxContext context;
    std::string version;
};

const char* fsrVersionPrefix(int32_t variant) {
    switch (variant) {
    case RESOWOLUTION_FSR_VERSION_4:
        return "4.";
    case RESOWOLUTION_FSR_VERSION_3_1:
        return "3.1.";
    case RESOWOLUTION_FSR_VERSION_2_3:
        return "2.3.";
    default:
        return nullptr;
    }
}

bool newerVersion(const char* a, const char* b) {
    while (*a != '\0' || *b != '\0') {
        char* endA = nullptr;
        char* endB = nullptr;
        unsigned long partA = std::strtoul(a, &endA, 10);
        unsigned long partB = std::strtoul(b, &endB, 10);
        if (partA != partB) {
            return partA > partB;
        }
        if (endA == a || endB == b) {
            return false;
        }
        a = *endA == '.' ? endA + 1 : endA;
        b = *endB == '.' ? endB + 1 : endB;
    }
    return false;
}

bool findFsrVersion(const ffxFunctions* ffx, VkDeviceContext& device, int32_t variant, uint64_t& out, std::string& error) {
    const char* prefix = fsrVersionPrefix(variant);
    if (prefix == nullptr) {
        return true;
    }

    uint64_t count = 0;
    ffxQueryDescGetVersions query{};
    query.header.type = FFX_API_QUERY_DESC_TYPE_GET_VERSIONS;
    query.createDescType = FFX_API_CREATE_CONTEXT_DESC_TYPE_UPSCALE;
    query.device = &device;
    query.outputCount = &count;
    if (ffx->Query(nullptr, &query.header) != FFX_API_RETURN_OK || count == 0) {
        error = "AMD FSR couldn't list its versions";
        return false;
    }

    std::vector<uint64_t> ids(count);
    std::vector<const char*> names(count);
    query.versionIds = ids.data();
    query.versionNames = names.data();
    if (ffx->Query(nullptr, &query.header) != FFX_API_RETURN_OK) {
        error = "AMD FSR couldn't list its versions";
        return false;
    }

    std::string available;
    const char* best = nullptr;
    const size_t prefixLength = std::strlen(prefix);
    for (uint64_t i = 0; i < count; i++) {
        const char* name = names[i];
        if (name == nullptr) {
            continue;
        }
        if (!available.empty()) {
            available += ", ";
        }
        available += name;
        if (std::strncmp(name, prefix, prefixLength) == 0 && (best == nullptr || newerVersion(name, best))) {
            best = name;
            out = ids[i];
        }
    }
    if (best != nullptr) {
        return true;
    }

    error = std::string("FSR ") + std::string(prefix, prefixLength - 1) + " isn't in this FSR runtime, which has " + available;
    return false;
}

std::unique_ptr<ProviderContext> fsrRuntimeCreate(const ContextDesc& desc, std::string& error) {
    const VulkanHandles& vulkan = desc.vulkan;
    PFN_vkGetDeviceProcAddr getDeviceProcAddr = resolveGetDeviceProcAddr(vulkan);
    if (getDeviceProcAddr == nullptr) {
        error = "AMD FSR couldn't resolve vkGetDeviceProcAddr";
        return nullptr;
    }

    const ffxFunctions* ffx = loadFunctions(error);
    if (ffx == nullptr) {
        return nullptr;
    }

    ffxCreateBackendVKDesc backend{};
    backend.header.type = FFX_API_CREATE_CONTEXT_DESC_TYPE_BACKEND_VK;
    backend.deviceContext = makeDeviceContext(vulkan, getDeviceProcAddr);

    ffxCreateContextDescUpscaleVersion version{};
    version.header.type = FFX_API_CREATE_CONTEXT_DESC_TYPE_UPSCALE_VERSION;
    version.header.pNext = &backend.header;
    version.version = FFX_UPSCALER_VERSION;

    uint64_t overrideId = 0;
    if (!findFsrVersion(ffx, backend.deviceContext, desc.variant, overrideId, error)) {
        return nullptr;
    }

    ffxOverrideVersion override{};
    override.header.type = FFX_API_DESC_TYPE_OVERRIDE_VERSION;
    override.header.pNext = &backend.header;
    override.versionId = overrideId;
    if (overrideId != 0) {
        version.header.pNext = &override.header;
    }

    ffxCreateContextDescUpscale create{};
    create.header.type = FFX_API_CREATE_CONTEXT_DESC_TYPE_UPSCALE;
    create.header.pNext = &version.header;
    create.maxRenderSize.width = desc.maxRenderWidth;
    create.maxRenderSize.height = desc.maxRenderHeight;
    create.maxUpscaleSize.width = desc.displayWidth;
    create.maxUpscaleSize.height = desc.displayHeight;
    create.fpMessage = onMessage;
    if ((desc.flags & RESOWOLUTION_FLAG_HDR) != 0) {
        create.flags |= FFX_UPSCALE_ENABLE_HIGH_DYNAMIC_RANGE;
    }
    if ((desc.flags & RESOWOLUTION_FLAG_DEPTH_INVERTED) != 0) {
        create.flags |= FFX_UPSCALE_ENABLE_DEPTH_INVERTED;
    }
    if ((desc.flags & RESOWOLUTION_FLAG_AUTO_EXPOSURE) != 0) {
        create.flags |= FFX_UPSCALE_ENABLE_AUTO_EXPOSURE;
    }

    ffxContext context = nullptr;
    ffxReturnCode_t result = ffx->CreateContext(&context, &create.header, nullptr);
    if (result != FFX_API_RETURN_OK || context == nullptr) {
        error = describeFailure("AMD FSR context creation", result);
        return nullptr;
    }

    return std::make_unique<FsrContext>(ffx, context);
}

#endif

struct FsrFeatureChain {
    VkPhysicalDeviceFeatures2 core{};
    VkPhysicalDeviceShaderFloat16Int8Features float16{};
    VkPhysicalDevice16BitStorageFeatures storage16{};
    VkPhysicalDeviceComputeShaderDerivativesFeaturesKHR derivatives{};
};

bool fsrDeviceRequirements(const VulkanHandles& vulkan, DeviceRequirements& out, std::string& error) {
    auto enumerateExtensions = reinterpret_cast<PFN_vkEnumerateDeviceExtensionProperties>(
        vulkan.getInstanceProcAddr(vulkan.instance, "vkEnumerateDeviceExtensionProperties"));
    auto getFeatures2 = reinterpret_cast<PFN_vkGetPhysicalDeviceFeatures2>(
        vulkan.getInstanceProcAddr(vulkan.instance, "vkGetPhysicalDeviceFeatures2"));
    if (enumerateExtensions == nullptr || getFeatures2 == nullptr) {
        error = "AMD FSR couldn't resolve Vulkan device query functions";
        return false;
    }

    uint32_t count = 0;
    if (enumerateExtensions(vulkan.physicalDevice, nullptr, &count, nullptr) != VK_SUCCESS) {
        error = "AMD FSR couldn't list device extensions";
        return false;
    }
    std::vector<VkExtensionProperties> extensions(count);
    if (enumerateExtensions(vulkan.physicalDevice, nullptr, &count, extensions.data()) != VK_SUCCESS) {
        error = "AMD FSR couldn't list device extensions";
        return false;
    }
    auto hasExtension = [&](const char* name) {
        return std::any_of(extensions.begin(), extensions.end(),
            [&](const VkExtensionProperties& extension) { return std::strcmp(extension.extensionName, name) == 0; });
    };

    FsrFeatureChain supported;
    supported.core.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_FEATURES_2;
    supported.float16.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_FLOAT16_INT8_FEATURES;
    supported.storage16.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_16BIT_STORAGE_FEATURES;
    supported.derivatives.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_COMPUTE_SHADER_DERIVATIVES_FEATURES_KHR;
    supported.core.pNext = &supported.float16;
    supported.float16.pNext = &supported.storage16;
    supported.storage16.pNext = &supported.derivatives;
    getFeatures2(vulkan.physicalDevice, &supported.core);

    bool float16 = hasExtension(VK_KHR_SHADER_FLOAT16_INT8_EXTENSION_NAME) && supported.float16.shaderFloat16 == VK_TRUE;
    bool storage16 = hasExtension(VK_KHR_16BIT_STORAGE_EXTENSION_NAME) && supported.storage16.storageBuffer16BitAccess == VK_TRUE;
    const char* derivativesExtension = hasExtension(VK_KHR_COMPUTE_SHADER_DERIVATIVES_EXTENSION_NAME)
        ? VK_KHR_COMPUTE_SHADER_DERIVATIVES_EXTENSION_NAME
        : hasExtension(VK_NV_COMPUTE_SHADER_DERIVATIVES_EXTENSION_NAME) ? VK_NV_COMPUTE_SHADER_DERIVATIVES_EXTENSION_NAME : nullptr;
    bool derivatives = derivativesExtension != nullptr && supported.derivatives.computeDerivativeGroupLinear == VK_TRUE;

    static FsrFeatureChain chain;
    chain = FsrFeatureChain{};
    out.extensions.clear();
    out.featureChain = nullptr;
    VkBaseOutStructure* tail = nullptr;
    auto append = [&](void* node) {
        auto* structure = static_cast<VkBaseOutStructure*>(node);
        if (tail == nullptr) {
            out.featureChain = structure;
        } else {
            tail->pNext = structure;
        }
        tail = structure;
    };

    // FP16 variants also use 16-bit integers; the built-in FSR writes through format-less storage images.
    const VkPhysicalDeviceFeatures& core = supported.core.features;
    if (core.shaderInt16 == VK_TRUE || core.shaderStorageImageWriteWithoutFormat == VK_TRUE) {
        chain.core.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_FEATURES_2;
        chain.core.features.shaderInt16 = core.shaderInt16;
        chain.core.features.shaderStorageImageWriteWithoutFormat = core.shaderStorageImageWriteWithoutFormat;
        append(&chain.core);
    }

    if (!float16) {
        return true;
    }

    chain.float16.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_FLOAT16_INT8_FEATURES;
    chain.float16.shaderFloat16 = VK_TRUE;
    append(&chain.float16);
    out.extensions.emplace_back(VK_KHR_SHADER_FLOAT16_INT8_EXTENSION_NAME);

    if (storage16) {
        chain.storage16.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_16BIT_STORAGE_FEATURES;
        chain.storage16.storageBuffer16BitAccess = VK_TRUE;
        append(&chain.storage16);
        out.extensions.emplace_back(VK_KHR_16BIT_STORAGE_EXTENSION_NAME);
    }

    if (derivatives) {
        chain.derivatives.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_COMPUTE_SHADER_DERIVATIVES_FEATURES_KHR;
        chain.derivatives.computeDerivativeGroupLinear = VK_TRUE;
        append(&chain.derivatives);
        out.extensions.emplace_back(derivativesExtension);
    }

    return true;
}

std::unique_ptr<ProviderContext> fsrCreate(const ContextDesc& desc, std::string& error) {
#ifdef _WIN32
    char setting[16] = {};
    DWORD length = GetEnvironmentVariableA("RESOWOLUTION_FSR_BACKEND", setting, sizeof(setting));
    if (!fsrBuiltinSelected(length > 0 && length < sizeof(setting) ? setting : nullptr)) {
        return fsrRuntimeCreate(desc, error);
    }
#endif
    return fsrBuiltinCreate(desc, error);
}

}

const Provider& fsrProvider() {
    static const Provider provider{"AMD FSR", fsrCreate, nullptr, fsrDeviceRequirements};
    return provider;
}

}
