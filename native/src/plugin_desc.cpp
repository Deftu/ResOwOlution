#include "plugin_desc.h"

namespace resowolution::detail {

static_assert(RWN_PLUGIN_IMAGE_COLOR == RESOWOLUTION_IMAGE_COLOR);
static_assert(RWN_PLUGIN_IMAGE_DEPTH == RESOWOLUTION_IMAGE_DEPTH);
static_assert(RWN_PLUGIN_IMAGE_OUTPUT == RESOWOLUTION_IMAGE_OUTPUT);
static_assert(RWN_PLUGIN_IMAGE_MOTION == RESOWOLUTION_IMAGE_MOTION);
static_assert(RWN_PLUGIN_IMAGE_COUNT <= RESOWOLUTION_IMAGE_COUNT);
static_assert(RWN_PLUGIN_PARAM_COUNT == RESOWOLUTION_PARAM_COUNT);

namespace {

RwnPluginImage toPlugin(const ImageRef& image) {
    return RwnPluginImage{image.image, image.view, image.format, image.width, image.height, image.layout};
}

}

RwnPluginVulkan toPluginVulkan(const VulkanHandles& vulkan) {
    return RwnPluginVulkan{vulkan.instance, vulkan.physicalDevice, vulkan.device, vulkan.getInstanceProcAddr, vulkan.getDeviceProcAddr};
}

RwnPluginContextDesc toPluginContextDesc(const ContextDesc& desc) {
    RwnPluginContextDesc plugin{};
    plugin.vulkan = toPluginVulkan(desc.vulkan);
    plugin.maxRenderWidth = desc.maxRenderWidth;
    plugin.maxRenderHeight = desc.maxRenderHeight;
    plugin.displayWidth = desc.displayWidth;
    plugin.displayHeight = desc.displayHeight;
    plugin.flags = desc.flags;
    plugin.variant = desc.variant;
    return plugin;
}

RwnPluginEvaluateDesc toPluginEvaluateDesc(const EvaluateDesc& desc) {
    RwnPluginEvaluateDesc plugin{};
    plugin.commandBuffer = desc.commandBuffer;
    for (int i = 0; i < RWN_PLUGIN_IMAGE_COUNT; i++) {
        plugin.images[i] = toPlugin(desc.images[i]);
    }
    plugin.reactiveMask = toPlugin(desc.reactiveMask);
    for (int i = 0; i < RWN_PLUGIN_PARAM_COUNT; i++) {
        plugin.params[i] = desc.params[i];
    }
    plugin.reset = desc.reset ? 1 : 0;
    return plugin;
}

}
