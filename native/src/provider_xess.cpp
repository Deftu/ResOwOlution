#include "provider.h"

#if RESOWOLUTION_HAS_XESS && defined(_WIN64)
#define RESOWOLUTION_XESS_ENABLED 1
#else
#define RESOWOLUTION_XESS_ENABLED 0
#endif

#if RESOWOLUTION_XESS_ENABLED
#include <algorithm>
#include <cmath>
#include <cstring>
#include <mutex>

#include <windows.h>

#include <xess/xess_vk.h>

#include "barrier.h"
#endif

namespace resowolution {

namespace {

#if RESOWOLUTION_XESS_ENABLED

constexpr const char* runtimeName = "libxess.dll";

constexpr const char* requiredExports[] = {
    "xessVKGetRequiredInstanceExtensions",
    "xessVKGetRequiredDeviceExtensions",
    "xessVKGetRequiredDeviceFeatures",
    "xessVKCreateContext",
    "xessVKInit",
    "xessVKExecute",
    "xessGetOptimalInputResolution",
    "xessSetVelocityScale",
    "xessDestroyContext",
};

std::string describe(xess_result_t result) {
    switch (result) {
        case XESS_RESULT_SUCCESS:
            return "success";
        case XESS_RESULT_WARNING_NONEXISTING_FOLDER:
            return "a folder it needs does not exist";
        case XESS_RESULT_WARNING_OLD_DRIVER:
            return "the graphics driver is out of date";
        case XESS_RESULT_ERROR_UNSUPPORTED_DEVICE:
            return "this GPU is not supported";
        case XESS_RESULT_ERROR_UNSUPPORTED_DRIVER:
            return "this graphics driver is not supported";
        case XESS_RESULT_ERROR_UNINITIALIZED:
            return "it was used before it was initialized";
        case XESS_RESULT_ERROR_INVALID_ARGUMENT:
            return "it got an invalid argument";
        case XESS_RESULT_ERROR_DEVICE_OUT_OF_MEMORY:
            return "the GPU ran out of memory";
        case XESS_RESULT_ERROR_DEVICE:
            return "the GPU reported an error";
        case XESS_RESULT_ERROR_NOT_IMPLEMENTED:
            return "the feature is not implemented";
        case XESS_RESULT_ERROR_INVALID_CONTEXT:
            return "the context is invalid";
        case XESS_RESULT_ERROR_OPERATION_IN_PROGRESS:
            return "an operation is still in progress";
        case XESS_RESULT_ERROR_UNSUPPORTED:
            return "the operation is not supported";
        case XESS_RESULT_ERROR_CANT_LOAD_LIBRARY:
            return "it could not load a library it needs";
        case XESS_RESULT_ERROR_WRONG_CALL_ORDER:
            return "its functions were called in the wrong order";
        default:
            return "unknown error " + std::to_string(static_cast<int>(result));
    }
}

bool check(xess_result_t result, const char* action, std::string& error) {
    if (result >= XESS_RESULT_SUCCESS) {
        return true;
    }
    error = std::string("Intel XeSS could not ") + action + ": " + describe(result);
    return false;
}

bool loadRuntime(std::string& error) {
    static std::mutex mutex;
    static bool loaded = false;
    std::lock_guard<std::mutex> lock(mutex);
    if (loaded) {
        return true;
    }

    const std::filesystem::path& directory = runtimeDirectory();
    if (directory.empty()) {
        error = "Intel XeSS can't start because the runtime folder hasn't been set";
        return false;
    }

    std::filesystem::path path = directory / "xess" / runtimeName;
    std::error_code exists;
    if (!std::filesystem::is_regular_file(path, exists)) {
        error = "Intel XeSS can't start because " + path.u8string() + " is missing";
        return false;
    }

    HMODULE module = LoadLibraryExW(path.c_str(), nullptr, LOAD_LIBRARY_SEARCH_DLL_LOAD_DIR | LOAD_LIBRARY_SEARCH_DEFAULT_DIRS);
    if (module == nullptr) {
        error = "Intel XeSS can't start because " + path.u8string() + " failed to load (Windows error " + std::to_string(GetLastError()) + ")";
        return false;
    }

    for (const char* name : requiredExports) {
        if (GetProcAddress(module, name) == nullptr) {
            FreeLibrary(module);
            error = "Intel XeSS can't start because " + path.u8string() + " has no " + name + "; it may be the wrong version";
            return false;
        }
    }

    loaded = true;
    return true;
}

struct DeviceFeatureChain {
    VkPhysicalDeviceFeatures2 head{};
    void* chain = nullptr;
};

DeviceFeatureChain& deviceFeatureChain() {
    static DeviceFeatureChain storage;
    return storage;
}

bool listDeviceExtensions(const VulkanHandles& vulkan, std::vector<VkExtensionProperties>& out, std::string& error) {
    auto enumerate = reinterpret_cast<PFN_vkEnumerateDeviceExtensionProperties>(vulkan.getInstanceProcAddr(vulkan.instance, "vkEnumerateDeviceExtensionProperties"));
    if (enumerate == nullptr) {
        error = "Intel XeSS can't check the GPU because vkEnumerateDeviceExtensionProperties is missing";
        return false;
    }

    uint32_t count = 0;
    if (enumerate(vulkan.physicalDevice, nullptr, &count, nullptr) != VK_SUCCESS) {
        error = "Intel XeSS can't read the GPU's extension list";
        return false;
    }

    out.resize(count);
    if (enumerate(vulkan.physicalDevice, nullptr, &count, out.data()) != VK_SUCCESS) {
        error = "Intel XeSS can't read the GPU's extension list";
        return false;
    }

    out.resize(count);
    return true;
}

bool hasExtension(const std::vector<VkExtensionProperties>& available, const char* name) {
    for (const VkExtensionProperties& extension : available) {
        if (std::strcmp(extension.extensionName, name) == 0) {
            return true;
        }
    }
    return false;
}

bool queryDeviceRequirements(const VulkanHandles& vulkan, DeviceRequirements& out, std::string& error) {
    uint32_t extensionCount = 0;
    const char* const* extensions = nullptr;
    if (!check(xessVKGetRequiredDeviceExtensions(vulkan.instance, vulkan.physicalDevice, &extensionCount, &extensions), "list the device extensions it needs", error)) {
        return false;
    }

    DeviceFeatureChain& features = deviceFeatureChain();
    features.head = VkPhysicalDeviceFeatures2{};
    features.head.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_FEATURES_2;
    features.chain = &features.head;
    if (!check(xessVKGetRequiredDeviceFeatures(vulkan.instance, vulkan.physicalDevice, &features.chain), "list the device features it needs", error)) {
        features.chain = nullptr;
        return false;
    }

    out.extensions.assign(extensions, extensions + extensionCount);
    out.featureChain = features.chain;

    std::vector<VkExtensionProperties> available;
    std::string ignored;
    if (listDeviceExtensions(vulkan, available, ignored)
        && hasExtension(available, VK_KHR_SHADER_INTEGER_DOT_PRODUCT_EXTENSION_NAME)
        && std::find(out.extensions.begin(), out.extensions.end(), VK_KHR_SHADER_INTEGER_DOT_PRODUCT_EXTENSION_NAME) == out.extensions.end()) {
        out.extensions.emplace_back(VK_KHR_SHADER_INTEGER_DOT_PRODUCT_EXTENSION_NAME);
    }
    return true;
}

bool xessInstanceExtensions(std::vector<std::string>& out, std::string& error) {
    if (!loadRuntime(error)) {
        return false;
    }

    uint32_t count = 0;
    const char* const* extensions = nullptr;
    uint32_t minApiVersion = 0;
    if (!check(xessVKGetRequiredInstanceExtensions(&count, &extensions, &minApiVersion), "list the instance extensions it needs", error)) {
        return false;
    }
    out.assign(extensions, extensions + count);
    return true;
}

bool xessDeviceRequirements(const VulkanHandles& vulkan, DeviceRequirements& out, std::string& error) {
    if (!loadRuntime(error)) {
        return false;
    }
    return queryDeviceRequirements(vulkan, out, error);
}

bool pickQuality(xess_context_handle_t context, const ContextDesc& desc, xess_quality_settings_t& out, std::string& error) {
    constexpr xess_quality_settings_t presets[] = {
        XESS_QUALITY_SETTING_AA,
        XESS_QUALITY_SETTING_ULTRA_QUALITY_PLUS,
        XESS_QUALITY_SETTING_ULTRA_QUALITY,
        XESS_QUALITY_SETTING_QUALITY,
        XESS_QUALITY_SETTING_BALANCED,
        XESS_QUALITY_SETTING_PERFORMANCE,
        XESS_QUALITY_SETTING_ULTRA_PERFORMANCE,
    };

    const xess_2d_t output{desc.displayWidth, desc.displayHeight};
    const double target = static_cast<double>(desc.maxRenderWidth) * desc.maxRenderHeight;
    bool found = false;
    bool foundInRange = false;
    double bestDistance = 0.0;
    for (xess_quality_settings_t preset : presets) {
        xess_2d_t optimal{};
        xess_2d_t minimum{};
        xess_2d_t maximum{};
        if (xessGetOptimalInputResolution(context, &output, preset, &optimal, &minimum, &maximum) < XESS_RESULT_SUCCESS) {
            continue;
        }
        bool inRange = desc.maxRenderWidth >= minimum.x && desc.maxRenderWidth <= maximum.x
            && desc.maxRenderHeight >= minimum.y && desc.maxRenderHeight <= maximum.y;
        double distance = std::abs(std::log(static_cast<double>(optimal.x) * optimal.y / target));
        if (!found || (inRange && !foundInRange) || (inRange == foundInRange && distance < bestDistance)) {
            found = true;
            foundInRange = inRange;
            bestDistance = distance;
            out = preset;
        }
    }

    if (!found) {
        error = "Intel XeSS has no quality preset for a " + std::to_string(desc.displayWidth) + "x" + std::to_string(desc.displayHeight) + " output";
        return false;
    }
    if (!foundInRange) {
        error = "Intel XeSS can't upscale " + std::to_string(desc.maxRenderWidth) + "x" + std::to_string(desc.maxRenderHeight) + " to " + std::to_string(desc.displayWidth) + "x" + std::to_string(desc.displayHeight) + "; the scale is outside what it supports";
        return false;
    }
    return true;
}

xess_vk_image_view_info describeImage(const ImageRef& ref, VkImageAspectFlags aspect) {
    xess_vk_image_view_info info{};
    info.imageView = ref.view;
    info.image = ref.image;
    info.subresourceRange = VkImageSubresourceRange{aspect, 0, 1, 0, 1};
    info.format = ref.format;
    info.width = ref.width;
    info.height = ref.height;
    return info;
}

class XessContext final : public ProviderContext {
public:
    XessContext(xess_context_handle_t context, PFN_vkCmdPipelineBarrier pipelineBarrier)
        : context(context), pipelineBarrier(pipelineBarrier) {}

    ~XessContext() override {
        xessDestroyContext(context);
    }

    int evaluate(const EvaluateDesc& desc, std::string& error) override {
        const ImageRef& color = desc.images[RESOWOLUTION_IMAGE_COLOR];
        const ImageRef& depth = desc.images[RESOWOLUTION_IMAGE_DEPTH];
        const ImageRef& motion = desc.images[RESOWOLUTION_IMAGE_MOTION];
        const ImageRef& output = desc.images[RESOWOLUTION_IMAGE_OUTPUT];
        const ImageRef& reactive = desc.reactiveMask;
        if (desc.commandBuffer == VK_NULL_HANDLE || color.view == VK_NULL_HANDLE || depth.view == VK_NULL_HANDLE
            || motion.view == VK_NULL_HANDLE || output.view == VK_NULL_HANDLE || reactive.view == VK_NULL_HANDLE) {
            error = "Intel XeSS needs a command buffer and color, depth, motion, reactive mask and output images";
            return RESOWOLUTION_RESULT_INVALID_ARGUMENT;
        }

        const VkImageAspectFlags depthAspects = depthAspect(depth.format);
        constexpr VkAccessFlags anyAccess = VK_ACCESS_MEMORY_READ_BIT | VK_ACCESS_MEMORY_WRITE_BIT;
        const VkImageMemoryBarrier before[] = {
            layoutBarrier(color.image, VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_LAYOUT_GENERAL, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, VK_ACCESS_MEMORY_WRITE_BIT, VK_ACCESS_SHADER_READ_BIT),
            layoutBarrier(depth.image, depthAspects, VK_IMAGE_LAYOUT_GENERAL, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, VK_ACCESS_MEMORY_WRITE_BIT, VK_ACCESS_SHADER_READ_BIT),
            layoutBarrier(motion.image, VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_LAYOUT_GENERAL, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, VK_ACCESS_MEMORY_WRITE_BIT, VK_ACCESS_SHADER_READ_BIT),
            layoutBarrier(reactive.image, VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_LAYOUT_GENERAL, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, VK_ACCESS_MEMORY_WRITE_BIT, VK_ACCESS_SHADER_READ_BIT),
            layoutBarrier(output.image, VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_LAYOUT_GENERAL, VK_IMAGE_LAYOUT_GENERAL, anyAccess, VK_ACCESS_SHADER_READ_BIT | VK_ACCESS_SHADER_WRITE_BIT),
        };
        pipelineBarrier(desc.commandBuffer, VK_PIPELINE_STAGE_ALL_COMMANDS_BIT, VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT, 0,
            0, nullptr, 0, nullptr, 5, before);

        xess_vk_execute_params_t params{};
        params.colorTexture = describeImage(color, VK_IMAGE_ASPECT_COLOR_BIT);
        params.velocityTexture = describeImage(motion, VK_IMAGE_ASPECT_COLOR_BIT);
        params.depthTexture = describeImage(depth, VK_IMAGE_ASPECT_DEPTH_BIT);
        params.responsivePixelMaskTexture = describeImage(reactive, VK_IMAGE_ASPECT_COLOR_BIT);
        params.outputTexture = describeImage(output, VK_IMAGE_ASPECT_COLOR_BIT);
        params.jitterOffsetX = desc.params[RESOWOLUTION_PARAM_JITTER_X];
        params.jitterOffsetY = desc.params[RESOWOLUTION_PARAM_JITTER_Y];
        params.exposureScale = 1.0f;
        params.resetHistory = desc.reset ? 1u : 0u;
        params.inputWidth = color.width;
        params.inputHeight = color.height;
        xess_result_t result = xessVKExecute(context, desc.commandBuffer, &params);

        const VkImageMemoryBarrier after[] = {
            layoutBarrier(color.image, VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, VK_IMAGE_LAYOUT_GENERAL, VK_ACCESS_SHADER_READ_BIT, anyAccess),
            layoutBarrier(depth.image, depthAspects, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, VK_IMAGE_LAYOUT_GENERAL, VK_ACCESS_SHADER_READ_BIT, anyAccess),
            layoutBarrier(motion.image, VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, VK_IMAGE_LAYOUT_GENERAL, VK_ACCESS_SHADER_READ_BIT, anyAccess),
            layoutBarrier(reactive.image, VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, VK_IMAGE_LAYOUT_GENERAL, VK_ACCESS_SHADER_READ_BIT, anyAccess),
            layoutBarrier(output.image, VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_LAYOUT_GENERAL, VK_IMAGE_LAYOUT_GENERAL, VK_ACCESS_SHADER_WRITE_BIT, anyAccess),
        };
        pipelineBarrier(desc.commandBuffer, VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT, VK_PIPELINE_STAGE_ALL_COMMANDS_BIT, 0,
            0, nullptr, 0, nullptr, 5, after);

        if (!check(result, "record the upscale", error)) {
            return RESOWOLUTION_RESULT_PROVIDER_ERROR;
        }
        return RESOWOLUTION_RESULT_OK;
    }

private:
    xess_context_handle_t context;
    PFN_vkCmdPipelineBarrier pipelineBarrier;
};

std::unique_ptr<ProviderContext> xessCreate(const ContextDesc& desc, std::string& error) {
    if (!loadRuntime(error)) {
        return nullptr;
    }

    const VulkanHandles& vulkan = desc.vulkan;
    auto pipelineBarrier = reinterpret_cast<PFN_vkCmdPipelineBarrier>(vulkan.getDeviceProcAddr(vulkan.device, "vkCmdPipelineBarrier"));
    if (pipelineBarrier == nullptr) {
        error = "Intel XeSS can't start because vkCmdPipelineBarrier is missing";
        return nullptr;
    }

    xess_context_handle_t context = nullptr;
    if (!check(xessVKCreateContext(vulkan.instance, vulkan.physicalDevice, vulkan.device, &context), "create a context", error)) {
        return nullptr;
    }
    auto result = std::make_unique<XessContext>(context, pipelineBarrier);

    xess_vk_init_params_t init{};
    init.outputResolution = xess_2d_t{desc.displayWidth, desc.displayHeight};
    if (!pickQuality(context, desc, init.qualitySetting, error)) {
        return nullptr;
    }
    init.initFlags = XESS_INIT_FLAG_RESPONSIVE_PIXEL_MASK;
    if ((desc.flags & RESOWOLUTION_FLAG_DEPTH_INVERTED) != 0) {
        init.initFlags |= XESS_INIT_FLAG_INVERTED_DEPTH;
    }
    if ((desc.flags & RESOWOLUTION_FLAG_HDR) == 0) {
        init.initFlags |= XESS_INIT_FLAG_LDR_INPUT_COLOR;
    }
    if ((desc.flags & RESOWOLUTION_FLAG_AUTO_EXPOSURE) != 0) {
        init.initFlags |= XESS_INIT_FLAG_ENABLE_AUTOEXPOSURE;
    }
    init.tempBufferHeap = VK_NULL_HANDLE;
    init.tempTextureHeap = VK_NULL_HANDLE;
    init.pipelineCache = VK_NULL_HANDLE;
    if (!check(xessVKInit(context, &init), "initialize", error)) {
        return nullptr;
    }

    if (!check(xessSetVelocityScale(context, -1.0f, -1.0f), "set the motion vector scale", error)) {
        return nullptr;
    }
    return result;
}

#else

bool xessUnavailable(std::string& error) {
    error = "Intel XeSS only works on 64-bit Windows";
    return false;
}

bool xessInstanceExtensions(std::vector<std::string>&, std::string& error) {
    return xessUnavailable(error);
}

bool xessDeviceRequirements(const VulkanHandles&, DeviceRequirements&, std::string& error) {
    return xessUnavailable(error);
}

std::unique_ptr<ProviderContext> xessCreate(const ContextDesc&, std::string& error) {
    xessUnavailable(error);
    return nullptr;
}

#endif

}

const Provider& xessProvider() {
    static const Provider provider{"Intel XeSS", xessCreate, xessInstanceExtensions, xessDeviceRequirements};
    return provider;
}

}
