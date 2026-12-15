#pragma once

#include "provider.h"
#include "resowolution_provider_plugin.h"

namespace resowolution::detail {

RwnPluginVulkan toPluginVulkan(const VulkanHandles& vulkan);
RwnPluginContextDesc toPluginContextDesc(const ContextDesc& desc);
RwnPluginEvaluateDesc toPluginEvaluateDesc(const EvaluateDesc& desc);

}
