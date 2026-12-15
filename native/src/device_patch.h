#pragma once

#include <string>
#include <vector>

#include <vulkan/vulkan.h>

#include "provider.h"

namespace resowolution::detail {

void appendUnique(std::vector<std::string>& into, const std::string& name);

const VkDeviceCreateInfo* mergeDeviceCreateInfo(const VkDeviceCreateInfo& original, const std::vector<DeviceRequirements>& requirements, std::string& error);

}
