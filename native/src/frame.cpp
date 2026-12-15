#include "frame.h"

#include <algorithm>
#include <array>
#include <cmath>
#include <cstddef>
#include <cstring>
#include <deque>

#include "barrier.h"
#include "motion.h"

namespace resowolution {

namespace {

constexpr uint32_t motionShader[] = {
#include "motion_vectors.comp.inc"
};

constexpr uint32_t reactiveShader[] = {
#include "reactive_mask.comp.inc"
};

constexpr uint32_t ringSize = 8;
constexpr uint32_t groupSize = 8;
constexpr VkFormat motionFormat = VK_FORMAT_R16G16_SFLOAT;
constexpr VkFormat reactiveFormat = VK_FORMAT_R32_SFLOAT;
constexpr VkFormat fallbackOutputFormat = VK_FORMAT_R16G16B16A16_SFLOAT;

struct Functions {
    PFN_vkGetPhysicalDeviceFormatProperties getPhysicalDeviceFormatProperties = nullptr;
    PFN_vkGetPhysicalDeviceMemoryProperties getPhysicalDeviceMemoryProperties = nullptr;
    PFN_vkGetPhysicalDeviceProperties getPhysicalDeviceProperties = nullptr;
    PFN_vkCreateImage createImage = nullptr;
    PFN_vkDestroyImage destroyImage = nullptr;
    PFN_vkGetImageMemoryRequirements getImageMemoryRequirements = nullptr;
    PFN_vkAllocateMemory allocateMemory = nullptr;
    PFN_vkFreeMemory freeMemory = nullptr;
    PFN_vkBindImageMemory bindImageMemory = nullptr;
    PFN_vkCreateImageView createImageView = nullptr;
    PFN_vkDestroyImageView destroyImageView = nullptr;
    PFN_vkCreateSampler createSampler = nullptr;
    PFN_vkDestroySampler destroySampler = nullptr;
    PFN_vkCreateDescriptorSetLayout createDescriptorSetLayout = nullptr;
    PFN_vkDestroyDescriptorSetLayout destroyDescriptorSetLayout = nullptr;
    PFN_vkCreatePipelineLayout createPipelineLayout = nullptr;
    PFN_vkDestroyPipelineLayout destroyPipelineLayout = nullptr;
    PFN_vkCreateShaderModule createShaderModule = nullptr;
    PFN_vkDestroyShaderModule destroyShaderModule = nullptr;
    PFN_vkCreateComputePipelines createComputePipelines = nullptr;
    PFN_vkDestroyPipeline destroyPipeline = nullptr;
    PFN_vkCreateDescriptorPool createDescriptorPool = nullptr;
    PFN_vkDestroyDescriptorPool destroyDescriptorPool = nullptr;
    PFN_vkAllocateDescriptorSets allocateDescriptorSets = nullptr;
    PFN_vkUpdateDescriptorSets updateDescriptorSets = nullptr;
    PFN_vkCmdPipelineBarrier cmdPipelineBarrier = nullptr;
    PFN_vkCmdBindPipeline cmdBindPipeline = nullptr;
    PFN_vkCmdBindDescriptorSets cmdBindDescriptorSets = nullptr;
    PFN_vkCmdPushConstants cmdPushConstants = nullptr;
    PFN_vkCmdDispatch cmdDispatch = nullptr;
    PFN_vkCmdCopyImage cmdCopyImage = nullptr;
    PFN_vkCmdBlitImage cmdBlitImage = nullptr;
    PFN_vkCmdClearColorImage cmdClearColorImage = nullptr;
    PFN_vkCreateQueryPool createQueryPool = nullptr;
    PFN_vkDestroyQueryPool destroyQueryPool = nullptr;
    PFN_vkCmdResetQueryPool cmdResetQueryPool = nullptr;
    PFN_vkCmdWriteTimestamp cmdWriteTimestamp = nullptr;
    PFN_vkGetQueryPoolResults getQueryPoolResults = nullptr;
};

template <typename T>
bool loadInstance(const VulkanHandles& vulkan, const char* name, T& out, std::string& error) {
    out = reinterpret_cast<T>(vulkan.getInstanceProcAddr(vulkan.instance, name));
    if (out == nullptr) {
        error = std::string("The Vulkan driver has no ") + name;
        return false;
    }
    return true;
}

template <typename T>
bool loadDevice(PFN_vkGetDeviceProcAddr getDeviceProcAddr, VkDevice device, const char* name, T& out, std::string& error) {
    out = reinterpret_cast<T>(getDeviceProcAddr(device, name));
    if (out == nullptr) {
        error = std::string("The Vulkan driver has no ") + name;
        return false;
    }
    return true;
}

void loadTimestampFunctions(const VulkanHandles& vulkan, PFN_vkGetDeviceProcAddr getDeviceProcAddr, Functions& f) {
    std::string ignored;
    VkDevice d = vulkan.device;
    bool loaded = loadInstance(vulkan, "vkGetPhysicalDeviceProperties", f.getPhysicalDeviceProperties, ignored)
        && loadDevice(getDeviceProcAddr, d, "vkCreateQueryPool", f.createQueryPool, ignored)
        && loadDevice(getDeviceProcAddr, d, "vkDestroyQueryPool", f.destroyQueryPool, ignored)
        && loadDevice(getDeviceProcAddr, d, "vkCmdResetQueryPool", f.cmdResetQueryPool, ignored)
        && loadDevice(getDeviceProcAddr, d, "vkCmdWriteTimestamp", f.cmdWriteTimestamp, ignored)
        && loadDevice(getDeviceProcAddr, d, "vkGetQueryPoolResults", f.getQueryPoolResults, ignored);
    if (!loaded) {
        f.getPhysicalDeviceProperties = nullptr;
    }
}

bool loadFunctions(const VulkanHandles& vulkan, Functions& f, std::string& error) {
    PFN_vkGetDeviceProcAddr getDeviceProcAddr = vulkan.getDeviceProcAddr;
    if (getDeviceProcAddr == nullptr && !loadInstance(vulkan, "vkGetDeviceProcAddr", getDeviceProcAddr, error)) {
        return false;
    }
    VkDevice d = vulkan.device;
    return loadInstance(vulkan, "vkGetPhysicalDeviceFormatProperties", f.getPhysicalDeviceFormatProperties, error)
        && loadInstance(vulkan, "vkGetPhysicalDeviceMemoryProperties", f.getPhysicalDeviceMemoryProperties, error)
        && loadDevice(getDeviceProcAddr, d, "vkCreateImage", f.createImage, error)
        && loadDevice(getDeviceProcAddr, d, "vkDestroyImage", f.destroyImage, error)
        && loadDevice(getDeviceProcAddr, d, "vkGetImageMemoryRequirements", f.getImageMemoryRequirements, error)
        && loadDevice(getDeviceProcAddr, d, "vkAllocateMemory", f.allocateMemory, error)
        && loadDevice(getDeviceProcAddr, d, "vkFreeMemory", f.freeMemory, error)
        && loadDevice(getDeviceProcAddr, d, "vkBindImageMemory", f.bindImageMemory, error)
        && loadDevice(getDeviceProcAddr, d, "vkCreateImageView", f.createImageView, error)
        && loadDevice(getDeviceProcAddr, d, "vkDestroyImageView", f.destroyImageView, error)
        && loadDevice(getDeviceProcAddr, d, "vkCreateSampler", f.createSampler, error)
        && loadDevice(getDeviceProcAddr, d, "vkDestroySampler", f.destroySampler, error)
        && loadDevice(getDeviceProcAddr, d, "vkCreateDescriptorSetLayout", f.createDescriptorSetLayout, error)
        && loadDevice(getDeviceProcAddr, d, "vkDestroyDescriptorSetLayout", f.destroyDescriptorSetLayout, error)
        && loadDevice(getDeviceProcAddr, d, "vkCreatePipelineLayout", f.createPipelineLayout, error)
        && loadDevice(getDeviceProcAddr, d, "vkDestroyPipelineLayout", f.destroyPipelineLayout, error)
        && loadDevice(getDeviceProcAddr, d, "vkCreateShaderModule", f.createShaderModule, error)
        && loadDevice(getDeviceProcAddr, d, "vkDestroyShaderModule", f.destroyShaderModule, error)
        && loadDevice(getDeviceProcAddr, d, "vkCreateComputePipelines", f.createComputePipelines, error)
        && loadDevice(getDeviceProcAddr, d, "vkDestroyPipeline", f.destroyPipeline, error)
        && loadDevice(getDeviceProcAddr, d, "vkCreateDescriptorPool", f.createDescriptorPool, error)
        && loadDevice(getDeviceProcAddr, d, "vkDestroyDescriptorPool", f.destroyDescriptorPool, error)
        && loadDevice(getDeviceProcAddr, d, "vkAllocateDescriptorSets", f.allocateDescriptorSets, error)
        && loadDevice(getDeviceProcAddr, d, "vkUpdateDescriptorSets", f.updateDescriptorSets, error)
        && loadDevice(getDeviceProcAddr, d, "vkCmdPipelineBarrier", f.cmdPipelineBarrier, error)
        && loadDevice(getDeviceProcAddr, d, "vkCmdBindPipeline", f.cmdBindPipeline, error)
        && loadDevice(getDeviceProcAddr, d, "vkCmdBindDescriptorSets", f.cmdBindDescriptorSets, error)
        && loadDevice(getDeviceProcAddr, d, "vkCmdPushConstants", f.cmdPushConstants, error)
        && loadDevice(getDeviceProcAddr, d, "vkCmdDispatch", f.cmdDispatch, error)
        && loadDevice(getDeviceProcAddr, d, "vkCmdCopyImage", f.cmdCopyImage, error)
        && loadDevice(getDeviceProcAddr, d, "vkCmdBlitImage", f.cmdBlitImage, error)
        && loadDevice(getDeviceProcAddr, d, "vkCmdClearColorImage", f.cmdClearColorImage, error)
        && (loadTimestampFunctions(vulkan, getDeviceProcAddr, f), true);
}

VkImageAspectFlags barrierAspect(VkFormat format) {
    return isDepthFormat(format) ? depthAspect(format) : VK_IMAGE_ASPECT_COLOR_BIT;
}

VkImageMemoryBarrier barrier(VkImage image, VkImageAspectFlags aspect, VkImageLayout from, VkAccessFlags srcAccess, VkAccessFlags dstAccess) {
    return layoutBarrier(image, aspect, from, VK_IMAGE_LAYOUT_GENERAL, srcAccess, dstAccess);
}

struct OwnedImage {
    VkImage image = VK_NULL_HANDLE;
    VkDeviceMemory memory = VK_NULL_HANDLE;
    VkImageView view = VK_NULL_HANDLE;
    VkFormat format = VK_FORMAT_UNDEFINED;
    uint32_t width = 0;
    uint32_t height = 0;
    bool initialized = false;
};

struct RetiredImage {
    OwnedImage image;
    uint64_t retiredAt = 0;
};

class VulkanFrameResources final : public FrameResources {
public:
    VulkanFrameResources(const ContextDesc& desc, const Functions& functions) : desc(desc), f(functions) {}

    ~VulkanFrameResources() override {
        VkDevice device = desc.vulkan.device;
        for (RetiredImage& retired : retiredImages) {
            destroyImage(retired.image);
        }
        destroyImage(output);
        destroyImage(motion);
        destroyImage(reactive);
        if (descriptorPool != VK_NULL_HANDLE) {
            f.destroyDescriptorPool(device, descriptorPool, nullptr);
        }
        destroyPipeline(motionPipeline);
        destroyPipeline(reactivePipeline);
        if (sampler != VK_NULL_HANDLE) {
            f.destroySampler(device, sampler, nullptr);
        }
        if (timestampPool != VK_NULL_HANDLE) {
            f.destroyQueryPool(device, timestampPool, nullptr);
        }
    }

    bool initialize(std::string& error) {
        if (!supports(motionFormat, VK_FORMAT_FEATURE_STORAGE_IMAGE_BIT | VK_FORMAT_FEATURE_SAMPLED_IMAGE_BIT)) {
            error = "This GPU can't write the motion vector format (RG16F) from a compute shader";
            return false;
        }
        if (!supports(reactiveFormat, VK_FORMAT_FEATURE_STORAGE_IMAGE_BIT | VK_FORMAT_FEATURE_SAMPLED_IMAGE_BIT)) {
            error = "This GPU can't write the reactive mask format (R32F) from a compute shader";
            return false;
        }
        const VkDescriptorSetLayoutBinding motionBindings[] = {
            {0, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, 1, VK_SHADER_STAGE_COMPUTE_BIT, nullptr},
            {1, VK_DESCRIPTOR_TYPE_STORAGE_IMAGE, 1, VK_SHADER_STAGE_COMPUTE_BIT, nullptr},
            {2, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, 1, VK_SHADER_STAGE_COMPUTE_BIT, nullptr},
            {3, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, 1, VK_SHADER_STAGE_COMPUTE_BIT, nullptr},
            {4, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, 1, VK_SHADER_STAGE_COMPUTE_BIT, nullptr},
        };
        const VkDescriptorSetLayoutBinding reactiveBindings[] = {
            {0, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, 1, VK_SHADER_STAGE_COMPUTE_BIT, nullptr},
            {1, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, 1, VK_SHADER_STAGE_COMPUTE_BIT, nullptr},
            {2, VK_DESCRIPTOR_TYPE_STORAGE_IMAGE, 1, VK_SHADER_STAGE_COMPUTE_BIT, nullptr},
            {3, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, 1, VK_SHADER_STAGE_COMPUTE_BIT, nullptr},
        };
        const float skyDepth = (desc.flags & RESOWOLUTION_FLAG_DEPTH_INVERTED) != 0 ? 0.0f : 1.0f;
        std::array<MotionSpecialization, detail::objectMotionModeCount> motionConstants{};
        std::array<VkSpecializationInfo, detail::objectMotionModeCount> motionVariants{};
        const VkSpecializationMapEntry motionEntries[] = {
            {0, offsetof(MotionSpecialization, skyDepth), sizeof(float)},
            {1, offsetof(MotionSpecialization, objectMotionMode), sizeof(int32_t)},
        };
        std::array<int32_t, detail::objectMotionModeCount> reactiveConstants{};
        std::array<VkSpecializationInfo, detail::objectMotionModeCount> reactiveVariants{};
        const VkSpecializationMapEntry reactiveEntry{0, 0, sizeof(int32_t)};
        for (int mode = 0; mode < detail::objectMotionModeCount; mode++) {
            motionConstants[mode] = MotionSpecialization{skyDepth, mode};
            motionVariants[mode] = VkSpecializationInfo{2, motionEntries, sizeof(MotionSpecialization), &motionConstants[mode]};
            reactiveConstants[mode] = mode;
            reactiveVariants[mode] = VkSpecializationInfo{1, &reactiveEntry, sizeof(int32_t), &reactiveConstants[mode]};
        }
        return createImage(motionFormat, desc.maxRenderWidth, desc.maxRenderHeight, motion, error)
            && createImage(reactiveFormat, desc.maxRenderWidth, desc.maxRenderHeight, reactive, error)
            && createSampler(error)
            && createPipeline(motionShader, sizeof(motionShader), motionBindings, 5, sizeof(PushConstants), motionVariants.data(), detail::objectMotionModeCount, "motion vector", motionPipeline, error)
            && createPipeline(reactiveShader, sizeof(reactiveShader), reactiveBindings, 4, 0, reactiveVariants.data(), detail::objectMotionModeCount, "reactive mask", reactivePipeline, error)
            && createDescriptors(error)
            && (createTimestamps(), true);
    }

    bool prepare(const EvaluateDesc& input, EvaluateDesc& providerInput, std::string& error) override {
        providerInput = input;
        frameIndex++;
        releaseRetiredImages();

        const ImageRef& color = input.images[RESOWOLUTION_IMAGE_COLOR];
        const ImageRef& depth = input.images[RESOWOLUTION_IMAGE_DEPTH];
        const ImageRef& target = input.images[RESOWOLUTION_IMAGE_OUTPUT];
        if (input.commandBuffer == VK_NULL_HANDLE || color.image == VK_NULL_HANDLE || depth.image == VK_NULL_HANDLE || target.image == VK_NULL_HANDLE) {
            error = "Upscaling needs a command buffer and color, depth and output images";
            return false;
        }
        if (!ensureOutput(target.format, error)) {
            return false;
        }
        beginTimestamps(input.commandBuffer);

        const bool generateMotion = input.images[RESOWOLUTION_IMAGE_MOTION].image == VK_NULL_HANDLE;
        const ImageRef& objectMotion = input.images[RESOWOLUTION_IMAGE_OBJECT_MOTION];
        const bool objectFlags = objectMotion.image != VK_NULL_HANDLE && detail::objectMotionMode(objectMotion.format) != detail::objectMotionNone;
        const bool buildReactive = input.images[RESOWOLUTION_IMAGE_OPAQUE_DEPTH].image != VK_NULL_HANDLE || objectFlags;
        if (generateMotion || buildReactive) {
            if (depth.view == VK_NULL_HANDLE) {
                error = "Motion vectors and the reactive mask need a depth image view";
                return false;
            }
            if (depth.width == 0 || depth.height == 0 || depth.width > motion.width || depth.height > motion.height) {
                error = "The render size " + std::to_string(depth.width) + "x" + std::to_string(depth.height)
                    + " doesn't fit the " + std::to_string(motion.width) + "x" + std::to_string(motion.height) + " the upscaler was created for";
                return false;
            }
        }
        if (generateMotion) {
            recordMotionVectors(input);
            providerInput.images[RESOWOLUTION_IMAGE_MOTION] = ImageRef{motion.image, motion.view, motion.format, motion.width, motion.height, VK_IMAGE_LAYOUT_GENERAL};
        }
        if (buildReactive) {
            recordReactiveMask(input);
            reactiveCleared = false;
        } else if (!reactiveCleared) {
            clearReactiveMask(input.commandBuffer);
            reactiveCleared = true;
        }
        providerInput.reactiveMask = ImageRef{reactive.image, reactive.view, reactive.format, reactive.width, reactive.height, VK_IMAGE_LAYOUT_GENERAL};

        VkImageMemoryBarrier barriers[4];
        uint32_t count = 0;
        barriers[count++] = barrier(color.image, VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_LAYOUT_GENERAL,
            VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT | VK_ACCESS_TRANSFER_WRITE_BIT, VK_ACCESS_SHADER_READ_BIT);
        barriers[count++] = barrier(output.image, VK_IMAGE_ASPECT_COLOR_BIT, output.initialized ? VK_IMAGE_LAYOUT_GENERAL : VK_IMAGE_LAYOUT_UNDEFINED,
            0, VK_ACCESS_SHADER_READ_BIT | VK_ACCESS_SHADER_WRITE_BIT | VK_ACCESS_MEMORY_WRITE_BIT);
        barriers[count++] = barrier(reactive.image, VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_LAYOUT_GENERAL,
            VK_ACCESS_SHADER_WRITE_BIT | VK_ACCESS_TRANSFER_WRITE_BIT, VK_ACCESS_SHADER_READ_BIT);
        if (generateMotion) {
            barriers[count++] = barrier(motion.image, VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_LAYOUT_GENERAL,
                VK_ACCESS_SHADER_WRITE_BIT, VK_ACCESS_SHADER_READ_BIT);
        } else {
            barriers[count++] = barrier(depth.image, depthAspect(depth.format), VK_IMAGE_LAYOUT_GENERAL,
                VK_ACCESS_DEPTH_STENCIL_ATTACHMENT_WRITE_BIT | VK_ACCESS_TRANSFER_WRITE_BIT, VK_ACCESS_SHADER_READ_BIT);
        }
        f.cmdPipelineBarrier(input.commandBuffer,
            VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT | VK_PIPELINE_STAGE_EARLY_FRAGMENT_TESTS_BIT | VK_PIPELINE_STAGE_LATE_FRAGMENT_TESTS_BIT
                | VK_PIPELINE_STAGE_TRANSFER_BIT | VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT,
            VK_PIPELINE_STAGE_ALL_COMMANDS_BIT, 0, 0, nullptr, 0, nullptr, count, barriers);
        output.initialized = true;

        providerInput.images[RESOWOLUTION_IMAGE_OUTPUT] = ImageRef{output.image, output.view, output.format, output.width, output.height, VK_IMAGE_LAYOUT_GENERAL};
        writeTimestamp(input.commandBuffer, 1);
        return true;
    }

    void finish(const EvaluateDesc& input, const EvaluateDesc& providerInput) override {
        const ImageRef& target = input.images[RESOWOLUTION_IMAGE_OUTPUT];
        const ImageRef& source = providerInput.images[RESOWOLUTION_IMAGE_OUTPUT];
        VkCommandBuffer cb = input.commandBuffer;
        writeTimestamp(cb, 2);

        const VkImageMemoryBarrier before[] = {
            barrier(source.image, VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_LAYOUT_GENERAL, VK_ACCESS_SHADER_WRITE_BIT | VK_ACCESS_MEMORY_WRITE_BIT, VK_ACCESS_TRANSFER_READ_BIT),
            barrier(target.image, VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_LAYOUT_GENERAL, VK_ACCESS_MEMORY_WRITE_BIT, VK_ACCESS_TRANSFER_WRITE_BIT),
        };
        f.cmdPipelineBarrier(cb, VK_PIPELINE_STAGE_ALL_COMMANDS_BIT, VK_PIPELINE_STAGE_TRANSFER_BIT, 0, 0, nullptr, 0, nullptr, 2, before);

        const uint32_t width = std::min(source.width, target.width);
        const uint32_t height = std::min(source.height, target.height);
        const VkImageSubresourceLayers layers{VK_IMAGE_ASPECT_COLOR_BIT, 0, 0, 1};
        if (source.format == target.format) {
            VkImageCopy region{};
            region.srcSubresource = layers;
            region.dstSubresource = layers;
            region.extent = VkExtent3D{width, height, 1};
            f.cmdCopyImage(cb, source.image, VK_IMAGE_LAYOUT_GENERAL, target.image, VK_IMAGE_LAYOUT_GENERAL, 1, &region);
        } else {
            VkImageBlit region{};
            region.srcSubresource = layers;
            region.dstSubresource = layers;
            region.srcOffsets[1] = VkOffset3D{static_cast<int32_t>(width), static_cast<int32_t>(height), 1};
            region.dstOffsets[1] = region.srcOffsets[1];
            f.cmdBlitImage(cb, source.image, VK_IMAGE_LAYOUT_GENERAL, target.image, VK_IMAGE_LAYOUT_GENERAL, 1, &region, VK_FILTER_NEAREST);
        }

        const VkImageMemoryBarrier after = barrier(target.image, VK_IMAGE_ASPECT_COLOR_BIT, VK_IMAGE_LAYOUT_GENERAL,
            VK_ACCESS_TRANSFER_WRITE_BIT, VK_ACCESS_MEMORY_READ_BIT | VK_ACCESS_MEMORY_WRITE_BIT);
        f.cmdPipelineBarrier(cb, VK_PIPELINE_STAGE_TRANSFER_BIT, VK_PIPELINE_STAGE_ALL_COMMANDS_BIT, 0, 0, nullptr, 0, nullptr, 1, &after);
        writeTimestamp(cb, 3);
        if (timestampPool != VK_NULL_HANDLE) {
            timestampPending[timestampSlot] = true;
        }
    }

    bool timings(float (&outMs)[FRAME_TIMING_COUNT]) const override {
        if (!hasTimings) {
            return false;
        }
        for (int i = 0; i < FRAME_TIMING_COUNT; i++) {
            outMs[i] = smoothedMs[i];
        }
        return true;
    }

private:
    // Read back a full ring later, so the read never waits on the GPU.
    static constexpr uint32_t TIMESTAMP_FRAMES = 4;
    static constexpr uint32_t TIMESTAMPS_PER_FRAME = FRAME_TIMING_COUNT + 1;
    static constexpr float TIMING_SMOOTHING = 0.1f;

    void createTimestamps() {
        if (f.getPhysicalDeviceProperties == nullptr) {
            return;
        }
        VkPhysicalDeviceProperties properties{};
        f.getPhysicalDeviceProperties(desc.vulkan.physicalDevice, &properties);
        if (!properties.limits.timestampComputeAndGraphics || properties.limits.timestampPeriod <= 0.0f) {
            return;
        }
        VkQueryPoolCreateInfo info{};
        info.sType = VK_STRUCTURE_TYPE_QUERY_POOL_CREATE_INFO;
        info.queryType = VK_QUERY_TYPE_TIMESTAMP;
        info.queryCount = TIMESTAMP_FRAMES * TIMESTAMPS_PER_FRAME;
        if (f.createQueryPool(desc.vulkan.device, &info, nullptr, &timestampPool) != VK_SUCCESS) {
            timestampPool = VK_NULL_HANDLE;
            return;
        }
        nanosPerTick = properties.limits.timestampPeriod;
    }

    void beginTimestamps(VkCommandBuffer cb) {
        if (timestampPool == VK_NULL_HANDLE) {
            return;
        }
        timestampSlot = static_cast<uint32_t>(frameIndex % TIMESTAMP_FRAMES);
        collectTimestamps(timestampSlot);
        f.cmdResetQueryPool(cb, timestampPool, timestampSlot * TIMESTAMPS_PER_FRAME, TIMESTAMPS_PER_FRAME);
        writeTimestamp(cb, 0);
    }

    void writeTimestamp(VkCommandBuffer cb, uint32_t index) {
        if (timestampPool != VK_NULL_HANDLE) {
            f.cmdWriteTimestamp(cb, VK_PIPELINE_STAGE_BOTTOM_OF_PIPE_BIT, timestampPool, timestampSlot * TIMESTAMPS_PER_FRAME + index);
        }
    }

    void collectTimestamps(uint32_t slot) {
        if (!timestampPending[slot]) {
            return;
        }
        timestampPending[slot] = false;
        uint64_t ticks[TIMESTAMPS_PER_FRAME];
        VkResult result = f.getQueryPoolResults(desc.vulkan.device, timestampPool, slot * TIMESTAMPS_PER_FRAME, TIMESTAMPS_PER_FRAME,
            sizeof(ticks), ticks, sizeof(uint64_t), VK_QUERY_RESULT_64_BIT);
        if (result != VK_SUCCESS) {
            return;
        }
        for (int i = 0; i < FRAME_TIMING_COUNT; i++) {
            const uint64_t from = ticks[i];
            const uint64_t to = ticks[i + 1];
            const float ms = to > from ? static_cast<float>(static_cast<double>(to - from) * nanosPerTick / 1.0e6) : 0.0f;
            smoothedMs[i] = hasTimings ? smoothedMs[i] + (ms - smoothedMs[i]) * TIMING_SMOOTHING : ms;
        }
        hasTimings = true;
    }

    VkQueryPool timestampPool = VK_NULL_HANDLE;
    double nanosPerTick = 0.0;
    uint32_t timestampSlot = 0;
    bool timestampPending[TIMESTAMP_FRAMES] = {};
    float smoothedMs[FRAME_TIMING_COUNT] = {};
    bool hasTimings = false;

    struct PushConstants {
        float reproject[16];
        float reprojectSky[16];
    };

    struct MotionSpecialization {
        float skyDepth;
        int32_t objectMotionMode;
    };

    bool supports(VkFormat format, VkFormatFeatureFlags features) const {
        VkFormatProperties properties{};
        f.getPhysicalDeviceFormatProperties(desc.vulkan.physicalDevice, format, &properties);
        return (properties.optimalTilingFeatures & features) == features;
    }

    bool findMemoryType(uint32_t typeBits, uint32_t& out) const {
        VkPhysicalDeviceMemoryProperties properties{};
        f.getPhysicalDeviceMemoryProperties(desc.vulkan.physicalDevice, &properties);
        for (uint32_t i = 0; i < properties.memoryTypeCount; i++) {
            if ((typeBits & (1u << i)) != 0 && (properties.memoryTypes[i].propertyFlags & VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT) != 0) {
                out = i;
                return true;
            }
        }
        for (uint32_t i = 0; i < properties.memoryTypeCount; i++) {
            if ((typeBits & (1u << i)) != 0) {
                out = i;
                return true;
            }
        }
        return false;
    }

    bool createImage(VkFormat format, uint32_t width, uint32_t height, OwnedImage& out, std::string& error) {
        VkDevice device = desc.vulkan.device;
        OwnedImage image;
        image.format = format;
        image.width = width;
        image.height = height;

        VkImageCreateInfo info{};
        info.sType = VK_STRUCTURE_TYPE_IMAGE_CREATE_INFO;
        info.imageType = VK_IMAGE_TYPE_2D;
        info.format = format;
        info.extent = VkExtent3D{width, height, 1};
        info.mipLevels = 1;
        info.arrayLayers = 1;
        info.samples = VK_SAMPLE_COUNT_1_BIT;
        info.tiling = VK_IMAGE_TILING_OPTIMAL;
        info.usage = VK_IMAGE_USAGE_STORAGE_BIT | VK_IMAGE_USAGE_SAMPLED_BIT | VK_IMAGE_USAGE_TRANSFER_SRC_BIT | VK_IMAGE_USAGE_TRANSFER_DST_BIT;
        info.sharingMode = VK_SHARING_MODE_EXCLUSIVE;
        info.initialLayout = VK_IMAGE_LAYOUT_UNDEFINED;
        if (f.createImage(device, &info, nullptr, &image.image) != VK_SUCCESS) {
            error = "Couldn't create a " + std::to_string(width) + "x" + std::to_string(height) + " upscaler image";
            return false;
        }

        VkMemoryRequirements requirements{};
        f.getImageMemoryRequirements(device, image.image, &requirements);
        VkMemoryAllocateInfo allocation{};
        allocation.sType = VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO;
        allocation.allocationSize = requirements.size;
        if (!findMemoryType(requirements.memoryTypeBits, allocation.memoryTypeIndex)
            || f.allocateMemory(device, &allocation, nullptr, &image.memory) != VK_SUCCESS
            || f.bindImageMemory(device, image.image, image.memory, 0) != VK_SUCCESS) {
            destroyImage(image);
            error = "Couldn't allocate GPU memory for a " + std::to_string(width) + "x" + std::to_string(height) + " upscaler image";
            return false;
        }

        VkImageViewCreateInfo view{};
        view.sType = VK_STRUCTURE_TYPE_IMAGE_VIEW_CREATE_INFO;
        view.image = image.image;
        view.viewType = VK_IMAGE_VIEW_TYPE_2D;
        view.format = format;
        view.subresourceRange = VkImageSubresourceRange{VK_IMAGE_ASPECT_COLOR_BIT, 0, 1, 0, 1};
        if (f.createImageView(device, &view, nullptr, &image.view) != VK_SUCCESS) {
            destroyImage(image);
            error = "Couldn't create a view for an upscaler image";
            return false;
        }

        out = image;
        return true;
    }

    void destroyImage(OwnedImage& image) {
        VkDevice device = desc.vulkan.device;
        if (image.view != VK_NULL_HANDLE) {
            f.destroyImageView(device, image.view, nullptr);
        }
        if (image.image != VK_NULL_HANDLE) {
            f.destroyImage(device, image.image, nullptr);
        }
        if (image.memory != VK_NULL_HANDLE) {
            f.freeMemory(device, image.memory, nullptr);
        }
        image = OwnedImage{};
    }

    bool ensureOutput(VkFormat targetFormat, std::string& error) {
        if (output.image != VK_NULL_HANDLE && outputTargetFormat == targetFormat) {
            return true;
        }
        VkFormat format = targetFormat;
        if (!supports(format, VK_FORMAT_FEATURE_STORAGE_IMAGE_BIT | VK_FORMAT_FEATURE_SAMPLED_IMAGE_BIT | VK_FORMAT_FEATURE_TRANSFER_SRC_BIT)) {
            format = fallbackOutputFormat;
            if (!supports(format, VK_FORMAT_FEATURE_STORAGE_IMAGE_BIT | VK_FORMAT_FEATURE_SAMPLED_IMAGE_BIT | VK_FORMAT_FEATURE_BLIT_SRC_BIT)) {
                error = "This GPU can't write the upscaler output format (RGBA16F) from a compute shader";
                return false;
            }
            if (!supports(targetFormat, VK_FORMAT_FEATURE_BLIT_DST_BIT)) {
                error = "This GPU can't copy the upscaled image into Minecraft's output format " + std::to_string(static_cast<int>(targetFormat));
                return false;
            }
        }
        if (output.image != VK_NULL_HANDLE && output.format == format) {
            outputTargetFormat = targetFormat;
            return true;
        }
        if (output.image != VK_NULL_HANDLE) {
            retiredImages.push_back(RetiredImage{output, frameIndex});
            output = OwnedImage{};
        }
        if (!createImage(format, desc.displayWidth, desc.displayHeight, output, error)) {
            return false;
        }
        outputTargetFormat = targetFormat;
        return true;
    }

    void releaseRetiredImages() {
        while (!retiredImages.empty() && frameIndex - retiredImages.front().retiredAt > ringSize) {
            destroyImage(retiredImages.front().image);
            retiredImages.pop_front();
        }
    }

    bool createSampler(std::string& error) {
        VkSamplerCreateInfo info{};
        info.sType = VK_STRUCTURE_TYPE_SAMPLER_CREATE_INFO;
        info.magFilter = VK_FILTER_NEAREST;
        info.minFilter = VK_FILTER_NEAREST;
        info.mipmapMode = VK_SAMPLER_MIPMAP_MODE_NEAREST;
        info.addressModeU = VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE;
        info.addressModeV = VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE;
        info.addressModeW = VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE;
        info.maxLod = 0.0f;
        if (f.createSampler(desc.vulkan.device, &info, nullptr, &sampler) != VK_SUCCESS) {
            error = "Couldn't create the depth sampler for motion vectors";
            return false;
        }
        return true;
    }

    struct ComputePipeline {
        VkDescriptorSetLayout setLayout = VK_NULL_HANDLE;
        VkPipelineLayout layout = VK_NULL_HANDLE;
        std::array<VkPipeline, detail::objectMotionModeCount> pipelines{};
        std::array<VkDescriptorSet, ringSize> sets{};
    };

    void destroyPipeline(ComputePipeline& target) {
        VkDevice device = desc.vulkan.device;
        for (VkPipeline pipeline : target.pipelines) {
            if (pipeline != VK_NULL_HANDLE) {
                f.destroyPipeline(device, pipeline, nullptr);
            }
        }
        if (target.layout != VK_NULL_HANDLE) {
            f.destroyPipelineLayout(device, target.layout, nullptr);
        }
        if (target.setLayout != VK_NULL_HANDLE) {
            f.destroyDescriptorSetLayout(device, target.setLayout, nullptr);
        }
        target = ComputePipeline{};
    }

    bool createPipeline(const uint32_t* code, size_t codeSize, const VkDescriptorSetLayoutBinding* bindings, uint32_t bindingCount,
        uint32_t pushSize, const VkSpecializationInfo* specializations, uint32_t variantCount, const std::string& name, ComputePipeline& out, std::string& error) {
        VkDevice device = desc.vulkan.device;
        VkDescriptorSetLayoutCreateInfo setInfo{};
        setInfo.sType = VK_STRUCTURE_TYPE_DESCRIPTOR_SET_LAYOUT_CREATE_INFO;
        setInfo.bindingCount = bindingCount;
        setInfo.pBindings = bindings;
        if (f.createDescriptorSetLayout(device, &setInfo, nullptr, &out.setLayout) != VK_SUCCESS) {
            error = "Couldn't create the " + name + " descriptor layout";
            return false;
        }

        const VkPushConstantRange pushRange{VK_SHADER_STAGE_COMPUTE_BIT, 0, pushSize};
        VkPipelineLayoutCreateInfo layoutInfo{};
        layoutInfo.sType = VK_STRUCTURE_TYPE_PIPELINE_LAYOUT_CREATE_INFO;
        layoutInfo.setLayoutCount = 1;
        layoutInfo.pSetLayouts = &out.setLayout;
        layoutInfo.pushConstantRangeCount = pushSize > 0 ? 1 : 0;
        layoutInfo.pPushConstantRanges = pushSize > 0 ? &pushRange : nullptr;
        if (f.createPipelineLayout(device, &layoutInfo, nullptr, &out.layout) != VK_SUCCESS) {
            error = "Couldn't create the " + name + " pipeline layout";
            return false;
        }

        VkShaderModuleCreateInfo moduleInfo{};
        moduleInfo.sType = VK_STRUCTURE_TYPE_SHADER_MODULE_CREATE_INFO;
        moduleInfo.codeSize = codeSize;
        moduleInfo.pCode = code;
        VkShaderModule module = VK_NULL_HANDLE;
        if (f.createShaderModule(device, &moduleInfo, nullptr, &module) != VK_SUCCESS) {
            error = "Couldn't load the " + name + " shader";
            return false;
        }

        VkResult result = VK_SUCCESS;
        for (uint32_t variant = 0; variant < variantCount && result == VK_SUCCESS; variant++) {
            VkComputePipelineCreateInfo pipelineInfo{};
            pipelineInfo.sType = VK_STRUCTURE_TYPE_COMPUTE_PIPELINE_CREATE_INFO;
            pipelineInfo.stage.sType = VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_CREATE_INFO;
            pipelineInfo.stage.stage = VK_SHADER_STAGE_COMPUTE_BIT;
            pipelineInfo.stage.module = module;
            pipelineInfo.stage.pName = "main";
            pipelineInfo.stage.pSpecializationInfo = specializations != nullptr ? &specializations[variant] : nullptr;
            pipelineInfo.layout = out.layout;
            result = f.createComputePipelines(device, VK_NULL_HANDLE, 1, &pipelineInfo, nullptr, &out.pipelines[variant]);
        }
        f.destroyShaderModule(device, module, nullptr);
        if (result != VK_SUCCESS) {
            error = "Couldn't create the " + name + " pipeline";
            return false;
        }
        return true;
    }

    bool allocateSets(ComputePipeline& target, std::string& error) {
        std::array<VkDescriptorSetLayout, ringSize> layouts;
        layouts.fill(target.setLayout);
        VkDescriptorSetAllocateInfo allocation{};
        allocation.sType = VK_STRUCTURE_TYPE_DESCRIPTOR_SET_ALLOCATE_INFO;
        allocation.descriptorPool = descriptorPool;
        allocation.descriptorSetCount = ringSize;
        allocation.pSetLayouts = layouts.data();
        if (f.allocateDescriptorSets(desc.vulkan.device, &allocation, target.sets.data()) != VK_SUCCESS) {
            error = "Couldn't allocate the upscaler descriptor sets";
            return false;
        }
        return true;
    }

    bool createDescriptors(std::string& error) {
        const VkDescriptorPoolSize sizes[] = {
            {VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, ringSize * 7},
            {VK_DESCRIPTOR_TYPE_STORAGE_IMAGE, ringSize * 2},
        };
        VkDescriptorPoolCreateInfo poolInfo{};
        poolInfo.sType = VK_STRUCTURE_TYPE_DESCRIPTOR_POOL_CREATE_INFO;
        poolInfo.maxSets = ringSize * 2;
        poolInfo.poolSizeCount = 2;
        poolInfo.pPoolSizes = sizes;
        if (f.createDescriptorPool(desc.vulkan.device, &poolInfo, nullptr, &descriptorPool) != VK_SUCCESS) {
            error = "Couldn't create the upscaler descriptor pool";
            return false;
        }
        return allocateSets(motionPipeline, error) && allocateSets(reactivePipeline, error);
    }

    VkDescriptorImageInfo sampled(const ImageRef& image) const {
        return VkDescriptorImageInfo{sampler, image.view, VK_IMAGE_LAYOUT_GENERAL};
    }

    VkWriteDescriptorSet write(VkDescriptorSet set, uint32_t binding, VkDescriptorType type, const VkDescriptorImageInfo* info) const {
        VkWriteDescriptorSet w{};
        w.sType = VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET;
        w.dstSet = set;
        w.dstBinding = binding;
        w.descriptorCount = 1;
        w.descriptorType = type;
        w.pImageInfo = info;
        return w;
    }

    VkImageMemoryBarrier readBarrier(const ImageRef& image) const {
        return barrier(image.image, barrierAspect(image.format), VK_IMAGE_LAYOUT_GENERAL,
            VK_ACCESS_DEPTH_STENCIL_ATTACHMENT_WRITE_BIT | VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT | VK_ACCESS_TRANSFER_WRITE_BIT, VK_ACCESS_SHADER_READ_BIT);
    }

    void recordMotionVectors(const EvaluateDesc& input) {
        const ImageRef& depth = input.images[RESOWOLUTION_IMAGE_DEPTH];
        const bool hasHand = input.images[RESOWOLUTION_IMAGE_HAND_DEPTH].image != VK_NULL_HANDLE;
        const ImageRef& hand = hasHand ? input.images[RESOWOLUTION_IMAGE_HAND_DEPTH] : depth;
        const ImageRef& noHand = hasHand ? input.images[RESOWOLUTION_IMAGE_NO_HAND_DEPTH] : depth;
        const ImageRef& objectInput = input.images[RESOWOLUTION_IMAGE_OBJECT_MOTION];
        const int objectMode = objectInput.image != VK_NULL_HANDLE ? detail::objectMotionMode(objectInput.format) : detail::objectMotionNone;
        const ImageRef& object = objectMode != detail::objectMotionNone ? objectInput : depth;
        VkCommandBuffer cb = input.commandBuffer;
        VkDescriptorSet set = motionPipeline.sets[frameIndex % ringSize];

        const VkDescriptorImageInfo depthInfo = sampled(depth);
        const VkDescriptorImageInfo motionInfo{VK_NULL_HANDLE, motion.view, VK_IMAGE_LAYOUT_GENERAL};
        const VkDescriptorImageInfo handInfo = sampled(hand);
        const VkDescriptorImageInfo noHandInfo = sampled(noHand);
        const VkDescriptorImageInfo objectInfo = sampled(object);
        const VkWriteDescriptorSet writes[] = {
            write(set, 0, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, &depthInfo),
            write(set, 1, VK_DESCRIPTOR_TYPE_STORAGE_IMAGE, &motionInfo),
            write(set, 2, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, &handInfo),
            write(set, 3, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, &noHandInfo),
            write(set, 4, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, &objectInfo),
        };
        f.updateDescriptorSets(desc.vulkan.device, 5, writes, 0, nullptr);

        VkImageMemoryBarrier before[5];
        uint32_t count = 0;
        before[count++] = readBarrier(depth);
        before[count++] = barrier(motion.image, VK_IMAGE_ASPECT_COLOR_BIT, motion.initialized ? VK_IMAGE_LAYOUT_GENERAL : VK_IMAGE_LAYOUT_UNDEFINED, 0, VK_ACCESS_SHADER_WRITE_BIT);
        if (hasHand) {
            before[count++] = readBarrier(hand);
            before[count++] = readBarrier(noHand);
        }
        if (objectMode != detail::objectMotionNone) {
            before[count++] = readBarrier(object);
        }
        f.cmdPipelineBarrier(cb, VK_PIPELINE_STAGE_ALL_COMMANDS_BIT, VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT, 0, 0, nullptr, 0, nullptr, count, before);
        motion.initialized = true;

        const detail::MotionTransform transform = detail::motionTransform(input.params, depth.width, depth.height, input.reset);
        PushConstants push{};
        std::memcpy(push.reproject, transform.reproject, sizeof(push.reproject));
        std::memcpy(push.reprojectSky, transform.reprojectSky, sizeof(push.reprojectSky));

        f.cmdBindPipeline(cb, VK_PIPELINE_BIND_POINT_COMPUTE, motionPipeline.pipelines[objectMode]);
        f.cmdBindDescriptorSets(cb, VK_PIPELINE_BIND_POINT_COMPUTE, motionPipeline.layout, 0, 1, &set, 0, nullptr);
        f.cmdPushConstants(cb, motionPipeline.layout, VK_SHADER_STAGE_COMPUTE_BIT, 0, sizeof(push), &push);
        f.cmdDispatch(cb, (depth.width + groupSize - 1) / groupSize, (depth.height + groupSize - 1) / groupSize, 1);
    }

    void recordReactiveMask(const EvaluateDesc& input) {
        const ImageRef& depth = input.images[RESOWOLUTION_IMAGE_DEPTH];
        const bool hasOpaque = input.images[RESOWOLUTION_IMAGE_OPAQUE_DEPTH].image != VK_NULL_HANDLE;
        const ImageRef& opaque = hasOpaque ? input.images[RESOWOLUTION_IMAGE_OPAQUE_DEPTH] : depth;
        const ImageRef& objectInput = input.images[RESOWOLUTION_IMAGE_OBJECT_MOTION];
        const int objectMode = objectInput.image != VK_NULL_HANDLE ? detail::objectMotionMode(objectInput.format) : detail::objectMotionNone;
        const ImageRef& object = objectMode != detail::objectMotionNone ? objectInput : depth;
        VkCommandBuffer cb = input.commandBuffer;
        VkDescriptorSet set = reactivePipeline.sets[frameIndex % ringSize];

        const VkDescriptorImageInfo depthInfo = sampled(depth);
        const VkDescriptorImageInfo opaqueInfo = sampled(opaque);
        const VkDescriptorImageInfo maskInfo{VK_NULL_HANDLE, reactive.view, VK_IMAGE_LAYOUT_GENERAL};
        const VkDescriptorImageInfo objectInfo = sampled(object);
        const VkWriteDescriptorSet writes[] = {
            write(set, 0, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, &depthInfo),
            write(set, 1, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, &opaqueInfo),
            write(set, 2, VK_DESCRIPTOR_TYPE_STORAGE_IMAGE, &maskInfo),
            write(set, 3, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, &objectInfo),
        };
        f.updateDescriptorSets(desc.vulkan.device, 4, writes, 0, nullptr);

        VkImageMemoryBarrier before[4];
        uint32_t count = 0;
        before[count++] = readBarrier(depth);
        before[count++] = barrier(reactive.image, VK_IMAGE_ASPECT_COLOR_BIT, reactive.initialized ? VK_IMAGE_LAYOUT_GENERAL : VK_IMAGE_LAYOUT_UNDEFINED,
            VK_ACCESS_SHADER_READ_BIT, VK_ACCESS_SHADER_WRITE_BIT);
        if (hasOpaque) {
            before[count++] = readBarrier(opaque);
        }
        if (objectMode != detail::objectMotionNone) {
            before[count++] = readBarrier(object);
        }
        f.cmdPipelineBarrier(cb, VK_PIPELINE_STAGE_ALL_COMMANDS_BIT, VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT, 0, 0, nullptr, 0, nullptr, count, before);
        reactive.initialized = true;

        f.cmdBindPipeline(cb, VK_PIPELINE_BIND_POINT_COMPUTE, reactivePipeline.pipelines[objectMode]);
        f.cmdBindDescriptorSets(cb, VK_PIPELINE_BIND_POINT_COMPUTE, reactivePipeline.layout, 0, 1, &set, 0, nullptr);
        f.cmdDispatch(cb, (depth.width + groupSize - 1) / groupSize, (depth.height + groupSize - 1) / groupSize, 1);
    }

    void clearReactiveMask(VkCommandBuffer cb) {
        const VkImageMemoryBarrier before = barrier(reactive.image, VK_IMAGE_ASPECT_COLOR_BIT,
            reactive.initialized ? VK_IMAGE_LAYOUT_GENERAL : VK_IMAGE_LAYOUT_UNDEFINED, VK_ACCESS_SHADER_READ_BIT, VK_ACCESS_TRANSFER_WRITE_BIT);
        f.cmdPipelineBarrier(cb, VK_PIPELINE_STAGE_ALL_COMMANDS_BIT, VK_PIPELINE_STAGE_TRANSFER_BIT, 0, 0, nullptr, 0, nullptr, 1, &before);
        reactive.initialized = true;

        const VkClearColorValue zero{};
        const VkImageSubresourceRange range{VK_IMAGE_ASPECT_COLOR_BIT, 0, 1, 0, 1};
        f.cmdClearColorImage(cb, reactive.image, VK_IMAGE_LAYOUT_GENERAL, &zero, 1, &range);
    }

    ContextDesc desc;
    Functions f;
    OwnedImage motion;
    OwnedImage reactive;
    OwnedImage output;
    VkFormat outputTargetFormat = VK_FORMAT_UNDEFINED;
    std::deque<RetiredImage> retiredImages;
    VkSampler sampler = VK_NULL_HANDLE;
    ComputePipeline motionPipeline;
    ComputePipeline reactivePipeline;
    VkDescriptorPool descriptorPool = VK_NULL_HANDLE;
    bool reactiveCleared = false;
    uint64_t frameIndex = 0;
};

}

std::unique_ptr<FrameResources> FrameResources::create(const ContextDesc& desc, std::string& error) {
    Functions functions;
    if (!loadFunctions(desc.vulkan, functions, error)) {
        return nullptr;
    }
    auto resources = std::make_unique<VulkanFrameResources>(desc, functions);
    if (!resources->initialize(error)) {
        return nullptr;
    }
    return resources;
}

}
