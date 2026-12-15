#include <type_traits>

#include <FidelityFX/host/backends/vk/ffx_vk.h>

PFN_vkGetDeviceProcAddr resowolution_ffx_vkGetDeviceProcAddr = nullptr;
PFN_vkGetPhysicalDeviceProperties resowolution_ffx_vkGetPhysicalDeviceProperties = nullptr;
PFN_vkGetPhysicalDeviceProperties2 resowolution_ffx_vkGetPhysicalDeviceProperties2 = nullptr;
PFN_vkGetPhysicalDeviceFeatures resowolution_ffx_vkGetPhysicalDeviceFeatures = nullptr;
PFN_vkGetPhysicalDeviceFeatures2 resowolution_ffx_vkGetPhysicalDeviceFeatures2 = nullptr;
PFN_vkGetPhysicalDeviceMemoryProperties resowolution_ffx_vkGetPhysicalDeviceMemoryProperties = nullptr;
PFN_vkEnumerateDeviceExtensionProperties resowolution_ffx_vkEnumerateDeviceExtensionProperties = nullptr;
PFN_vkCreateBuffer resowolution_ffx_vkCreateBuffer = nullptr;

bool resowolutionFfxLoadFunctions(VkInstance instance, PFN_vkGetInstanceProcAddr getInstanceProcAddr) {
    auto load = [&](auto& out, const char* name) {
        out = reinterpret_cast<std::remove_reference_t<decltype(out)>>(getInstanceProcAddr(instance, name));
        return out != nullptr;
    };
    bool ok = load(resowolution_ffx_vkGetDeviceProcAddr, "vkGetDeviceProcAddr");
    ok &= load(resowolution_ffx_vkGetPhysicalDeviceProperties, "vkGetPhysicalDeviceProperties");
    ok &= load(resowolution_ffx_vkGetPhysicalDeviceProperties2, "vkGetPhysicalDeviceProperties2");
    ok &= load(resowolution_ffx_vkGetPhysicalDeviceFeatures, "vkGetPhysicalDeviceFeatures");
    ok &= load(resowolution_ffx_vkGetPhysicalDeviceFeatures2, "vkGetPhysicalDeviceFeatures2");
    ok &= load(resowolution_ffx_vkGetPhysicalDeviceMemoryProperties, "vkGetPhysicalDeviceMemoryProperties");
    ok &= load(resowolution_ffx_vkEnumerateDeviceExtensionProperties, "vkEnumerateDeviceExtensionProperties");
    ok &= load(resowolution_ffx_vkCreateBuffer, "vkCreateBuffer");
    return ok;
}

// Frame generation swapchains aren't built; the backend only stores this pointer.
FfxErrorCode ffxSetFrameGenerationConfigToSwapchainVK(FfxFrameGenerationConfig const*) {
    return FFX_ERROR_INVALID_ARGUMENT;
}
