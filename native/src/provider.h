#pragma once

#include <cstdint>
#include <filesystem>
#include <memory>
#include <string>
#include <vector>

#include <vulkan/vulkan.h>

#include "resowolution_native.h"

namespace resowolution {

struct VulkanHandles {
    VkInstance instance = VK_NULL_HANDLE;
    VkPhysicalDevice physicalDevice = VK_NULL_HANDLE;
    VkDevice device = VK_NULL_HANDLE;
    PFN_vkGetInstanceProcAddr getInstanceProcAddr = nullptr;
    PFN_vkGetDeviceProcAddr getDeviceProcAddr = nullptr;
};

struct ContextDesc {
    VulkanHandles vulkan;
    uint32_t maxRenderWidth = 0;
    uint32_t maxRenderHeight = 0;
    uint32_t displayWidth = 0;
    uint32_t displayHeight = 0;
    int32_t flags = 0;
    int32_t variant = 0;
};

struct ImageRef {
    VkImage image = VK_NULL_HANDLE;
    VkImageView view = VK_NULL_HANDLE;
    VkFormat format = VK_FORMAT_UNDEFINED;
    uint32_t width = 0;
    uint32_t height = 0;
    VkImageLayout layout = VK_IMAGE_LAYOUT_UNDEFINED;
};

struct EvaluateDesc {
    VkCommandBuffer commandBuffer = VK_NULL_HANDLE;
    ImageRef images[RESOWOLUTION_IMAGE_COUNT];
    ImageRef reactiveMask;
    float params[RESOWOLUTION_PARAM_COUNT] = {};
    bool reset = false;
};

struct DeviceRequirements {
    std::vector<std::string> extensions;
    void* featureChain = nullptr;
};

class ProviderContext {
public:
    virtual ~ProviderContext() = default;
    virtual int evaluate(const EvaluateDesc& desc, std::string& error) = 0;

    virtual const char* versionName() const { return nullptr; }
};

struct Provider {
    const char* name;
    std::unique_ptr<ProviderContext> (*create)(const ContextDesc& desc, std::string& error);
    bool (*instanceExtensions)(std::vector<std::string>& out, std::string& error);
    bool (*deviceRequirements)(const VulkanHandles& vulkan, DeviceRequirements& out, std::string& error);
};

const std::filesystem::path& runtimeDirectory();

const Provider& fsrProvider();
const Provider& dlssProvider();
const Provider& xessProvider();

}
