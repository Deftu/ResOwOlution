#include "device_patch.h"

#include <cstddef>
#include <cstdint>
#include <cstring>
#include <memory>
#include <mutex>

namespace resowolution::detail {

namespace {

struct DevicePatch {
    VkDeviceCreateInfo info{};
    std::vector<std::string> extensionNames;
    std::vector<const char*> extensionPointers;
    std::vector<std::unique_ptr<uint64_t[]>> structs;
};

std::mutex devicePatchMutex;
std::unique_ptr<DevicePatch> devicePatch;

struct FeatureStruct {
    VkStructureType type;
    size_t size;
};

constexpr FeatureStruct featureStructs[] = {
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_FEATURES_2, sizeof(VkPhysicalDeviceFeatures2)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_1_FEATURES, sizeof(VkPhysicalDeviceVulkan11Features)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_2_FEATURES, sizeof(VkPhysicalDeviceVulkan12Features)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_3_FEATURES, sizeof(VkPhysicalDeviceVulkan13Features)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_4_FEATURES, sizeof(VkPhysicalDeviceVulkan14Features)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_16BIT_STORAGE_FEATURES, sizeof(VkPhysicalDevice16BitStorageFeatures)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_8BIT_STORAGE_FEATURES, sizeof(VkPhysicalDevice8BitStorageFeatures)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_FLOAT16_INT8_FEATURES, sizeof(VkPhysicalDeviceShaderFloat16Int8Features)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_TIMELINE_SEMAPHORE_FEATURES, sizeof(VkPhysicalDeviceTimelineSemaphoreFeatures)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_BUFFER_DEVICE_ADDRESS_FEATURES, sizeof(VkPhysicalDeviceBufferDeviceAddressFeatures)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_DESCRIPTOR_INDEXING_FEATURES, sizeof(VkPhysicalDeviceDescriptorIndexingFeatures)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SCALAR_BLOCK_LAYOUT_FEATURES, sizeof(VkPhysicalDeviceScalarBlockLayoutFeatures)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SYNCHRONIZATION_2_FEATURES, sizeof(VkPhysicalDeviceSynchronization2Features)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_DYNAMIC_RENDERING_FEATURES, sizeof(VkPhysicalDeviceDynamicRenderingFeatures)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_SUBGROUP_EXTENDED_TYPES_FEATURES, sizeof(VkPhysicalDeviceShaderSubgroupExtendedTypesFeatures)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_MAINTENANCE_4_FEATURES, sizeof(VkPhysicalDeviceMaintenance4Features)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_HOST_QUERY_RESET_FEATURES, sizeof(VkPhysicalDeviceHostQueryResetFeatures)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_MEMORY_MODEL_FEATURES, sizeof(VkPhysicalDeviceVulkanMemoryModelFeatures)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_INTEGER_DOT_PRODUCT_FEATURES, sizeof(VkPhysicalDeviceShaderIntegerDotProductFeatures)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SAMPLER_YCBCR_CONVERSION_FEATURES, sizeof(VkPhysicalDeviceSamplerYcbcrConversionFeatures)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_DRAW_PARAMETERS_FEATURES, sizeof(VkPhysicalDeviceShaderDrawParametersFeatures)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_MULTIVIEW_FEATURES, sizeof(VkPhysicalDeviceMultiviewFeatures)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_IMAGELESS_FRAMEBUFFER_FEATURES, sizeof(VkPhysicalDeviceImagelessFramebufferFeatures)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_UNIFORM_BUFFER_STANDARD_LAYOUT_FEATURES, sizeof(VkPhysicalDeviceUniformBufferStandardLayoutFeatures)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SEPARATE_DEPTH_STENCIL_LAYOUTS_FEATURES, sizeof(VkPhysicalDeviceSeparateDepthStencilLayoutsFeatures)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VARIABLE_POINTERS_FEATURES, sizeof(VkPhysicalDeviceVariablePointersFeatures)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_PROTECTED_MEMORY_FEATURES, sizeof(VkPhysicalDeviceProtectedMemoryFeatures)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_DEMOTE_TO_HELPER_INVOCATION_FEATURES, sizeof(VkPhysicalDeviceShaderDemoteToHelperInvocationFeatures)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SUBGROUP_SIZE_CONTROL_FEATURES, sizeof(VkPhysicalDeviceSubgroupSizeControlFeatures)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_COOPERATIVE_MATRIX_FEATURES_KHR, sizeof(VkPhysicalDeviceCooperativeMatrixFeaturesKHR)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_MUTABLE_DESCRIPTOR_TYPE_FEATURES_EXT, sizeof(VkPhysicalDeviceMutableDescriptorTypeFeaturesEXT)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_MULTI_DRAW_FEATURES_EXT, sizeof(VkPhysicalDeviceMultiDrawFeaturesEXT)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_EXTENDED_DYNAMIC_STATE_FEATURES_EXT, sizeof(VkPhysicalDeviceExtendedDynamicStateFeaturesEXT)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_INDEX_TYPE_UINT8_FEATURES_EXT, sizeof(VkPhysicalDeviceIndexTypeUint8FeaturesEXT)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VERTEX_ATTRIBUTE_DIVISOR_FEATURES, sizeof(VkPhysicalDeviceVertexAttributeDivisorFeatures)},
    {VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_COMPUTE_SHADER_DERIVATIVES_FEATURES_KHR, sizeof(VkPhysicalDeviceComputeShaderDerivativesFeaturesKHR)},
};

size_t featureStructSize(VkStructureType type) {
    for (const FeatureStruct& known : featureStructs) {
        if (known.type == type) {
            return known.size;
        }
    }
    return 0;
}

void mergeBooleans(void* destination, const void* source, size_t offset, size_t size) {
    auto* dst = static_cast<unsigned char*>(destination);
    auto* src = static_cast<const unsigned char*>(source);
    for (; offset + sizeof(VkBool32) <= size; offset += sizeof(VkBool32)) {
        VkBool32 a;
        VkBool32 b;
        std::memcpy(&a, dst + offset, sizeof(a));
        std::memcpy(&b, src + offset, sizeof(b));
        a = (a != VK_FALSE || b != VK_FALSE) ? VK_TRUE : VK_FALSE;
        std::memcpy(dst + offset, &a, sizeof(a));
    }
}

#define RESOWOLUTION_FOLD(field) target->field = (target->field != VK_FALSE || source->field != VK_FALSE) ? VK_TRUE : VK_FALSE

VkStructureType coreFeatureStruct(VkStructureType type) {
    switch (type) {
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_16BIT_STORAGE_FEATURES:
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_MULTIVIEW_FEATURES:
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VARIABLE_POINTERS_FEATURES:
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_PROTECTED_MEMORY_FEATURES:
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SAMPLER_YCBCR_CONVERSION_FEATURES:
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_DRAW_PARAMETERS_FEATURES:
            return VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_1_FEATURES;
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_8BIT_STORAGE_FEATURES:
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_FLOAT16_INT8_FEATURES:
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_DESCRIPTOR_INDEXING_FEATURES:
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SCALAR_BLOCK_LAYOUT_FEATURES:
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_IMAGELESS_FRAMEBUFFER_FEATURES:
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_UNIFORM_BUFFER_STANDARD_LAYOUT_FEATURES:
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_SUBGROUP_EXTENDED_TYPES_FEATURES:
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SEPARATE_DEPTH_STENCIL_LAYOUTS_FEATURES:
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_HOST_QUERY_RESET_FEATURES:
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_TIMELINE_SEMAPHORE_FEATURES:
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_BUFFER_DEVICE_ADDRESS_FEATURES:
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_MEMORY_MODEL_FEATURES:
            return VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_2_FEATURES;
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SYNCHRONIZATION_2_FEATURES:
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_DYNAMIC_RENDERING_FEATURES:
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_MAINTENANCE_4_FEATURES:
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_INTEGER_DOT_PRODUCT_FEATURES:
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_DEMOTE_TO_HELPER_INVOCATION_FEATURES:
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SUBGROUP_SIZE_CONTROL_FEATURES:
            return VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_3_FEATURES;
        default:
            return VK_STRUCTURE_TYPE_MAX_ENUM;
    }
}

void foldVulkan11(VkPhysicalDeviceVulkan11Features* target, const VkBaseOutStructure* node) {
    switch (node->sType) {
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_16BIT_STORAGE_FEATURES: {
            auto* source = reinterpret_cast<const VkPhysicalDevice16BitStorageFeatures*>(node);
            RESOWOLUTION_FOLD(storageBuffer16BitAccess);
            RESOWOLUTION_FOLD(uniformAndStorageBuffer16BitAccess);
            RESOWOLUTION_FOLD(storagePushConstant16);
            RESOWOLUTION_FOLD(storageInputOutput16);
            break;
        }
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_MULTIVIEW_FEATURES: {
            auto* source = reinterpret_cast<const VkPhysicalDeviceMultiviewFeatures*>(node);
            RESOWOLUTION_FOLD(multiview);
            RESOWOLUTION_FOLD(multiviewGeometryShader);
            RESOWOLUTION_FOLD(multiviewTessellationShader);
            break;
        }
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VARIABLE_POINTERS_FEATURES: {
            auto* source = reinterpret_cast<const VkPhysicalDeviceVariablePointersFeatures*>(node);
            RESOWOLUTION_FOLD(variablePointersStorageBuffer);
            RESOWOLUTION_FOLD(variablePointers);
            break;
        }
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_PROTECTED_MEMORY_FEATURES: {
            auto* source = reinterpret_cast<const VkPhysicalDeviceProtectedMemoryFeatures*>(node);
            RESOWOLUTION_FOLD(protectedMemory);
            break;
        }
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SAMPLER_YCBCR_CONVERSION_FEATURES: {
            auto* source = reinterpret_cast<const VkPhysicalDeviceSamplerYcbcrConversionFeatures*>(node);
            RESOWOLUTION_FOLD(samplerYcbcrConversion);
            break;
        }
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_DRAW_PARAMETERS_FEATURES: {
            auto* source = reinterpret_cast<const VkPhysicalDeviceShaderDrawParametersFeatures*>(node);
            RESOWOLUTION_FOLD(shaderDrawParameters);
            break;
        }
        default:
            break;
    }
}

void foldVulkan12(VkPhysicalDeviceVulkan12Features* target, const VkBaseOutStructure* node) {
    switch (node->sType) {
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_8BIT_STORAGE_FEATURES: {
            auto* source = reinterpret_cast<const VkPhysicalDevice8BitStorageFeatures*>(node);
            RESOWOLUTION_FOLD(storageBuffer8BitAccess);
            RESOWOLUTION_FOLD(uniformAndStorageBuffer8BitAccess);
            RESOWOLUTION_FOLD(storagePushConstant8);
            break;
        }
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_FLOAT16_INT8_FEATURES: {
            auto* source = reinterpret_cast<const VkPhysicalDeviceShaderFloat16Int8Features*>(node);
            RESOWOLUTION_FOLD(shaderFloat16);
            RESOWOLUTION_FOLD(shaderInt8);
            break;
        }
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_DESCRIPTOR_INDEXING_FEATURES: {
            auto* source = reinterpret_cast<const VkPhysicalDeviceDescriptorIndexingFeatures*>(node);
            RESOWOLUTION_FOLD(shaderInputAttachmentArrayDynamicIndexing);
            RESOWOLUTION_FOLD(shaderUniformTexelBufferArrayDynamicIndexing);
            RESOWOLUTION_FOLD(shaderStorageTexelBufferArrayDynamicIndexing);
            RESOWOLUTION_FOLD(shaderUniformBufferArrayNonUniformIndexing);
            RESOWOLUTION_FOLD(shaderSampledImageArrayNonUniformIndexing);
            RESOWOLUTION_FOLD(shaderStorageBufferArrayNonUniformIndexing);
            RESOWOLUTION_FOLD(shaderStorageImageArrayNonUniformIndexing);
            RESOWOLUTION_FOLD(shaderInputAttachmentArrayNonUniformIndexing);
            RESOWOLUTION_FOLD(shaderUniformTexelBufferArrayNonUniformIndexing);
            RESOWOLUTION_FOLD(shaderStorageTexelBufferArrayNonUniformIndexing);
            RESOWOLUTION_FOLD(descriptorBindingUniformBufferUpdateAfterBind);
            RESOWOLUTION_FOLD(descriptorBindingSampledImageUpdateAfterBind);
            RESOWOLUTION_FOLD(descriptorBindingStorageImageUpdateAfterBind);
            RESOWOLUTION_FOLD(descriptorBindingStorageBufferUpdateAfterBind);
            RESOWOLUTION_FOLD(descriptorBindingUniformTexelBufferUpdateAfterBind);
            RESOWOLUTION_FOLD(descriptorBindingStorageTexelBufferUpdateAfterBind);
            RESOWOLUTION_FOLD(descriptorBindingUpdateUnusedWhilePending);
            RESOWOLUTION_FOLD(descriptorBindingPartiallyBound);
            RESOWOLUTION_FOLD(descriptorBindingVariableDescriptorCount);
            RESOWOLUTION_FOLD(runtimeDescriptorArray);
            break;
        }
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SCALAR_BLOCK_LAYOUT_FEATURES: {
            auto* source = reinterpret_cast<const VkPhysicalDeviceScalarBlockLayoutFeatures*>(node);
            RESOWOLUTION_FOLD(scalarBlockLayout);
            break;
        }
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_IMAGELESS_FRAMEBUFFER_FEATURES: {
            auto* source = reinterpret_cast<const VkPhysicalDeviceImagelessFramebufferFeatures*>(node);
            RESOWOLUTION_FOLD(imagelessFramebuffer);
            break;
        }
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_UNIFORM_BUFFER_STANDARD_LAYOUT_FEATURES: {
            auto* source = reinterpret_cast<const VkPhysicalDeviceUniformBufferStandardLayoutFeatures*>(node);
            RESOWOLUTION_FOLD(uniformBufferStandardLayout);
            break;
        }
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_SUBGROUP_EXTENDED_TYPES_FEATURES: {
            auto* source = reinterpret_cast<const VkPhysicalDeviceShaderSubgroupExtendedTypesFeatures*>(node);
            RESOWOLUTION_FOLD(shaderSubgroupExtendedTypes);
            break;
        }
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SEPARATE_DEPTH_STENCIL_LAYOUTS_FEATURES: {
            auto* source = reinterpret_cast<const VkPhysicalDeviceSeparateDepthStencilLayoutsFeatures*>(node);
            RESOWOLUTION_FOLD(separateDepthStencilLayouts);
            break;
        }
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_HOST_QUERY_RESET_FEATURES: {
            auto* source = reinterpret_cast<const VkPhysicalDeviceHostQueryResetFeatures*>(node);
            RESOWOLUTION_FOLD(hostQueryReset);
            break;
        }
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_TIMELINE_SEMAPHORE_FEATURES: {
            auto* source = reinterpret_cast<const VkPhysicalDeviceTimelineSemaphoreFeatures*>(node);
            RESOWOLUTION_FOLD(timelineSemaphore);
            break;
        }
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_BUFFER_DEVICE_ADDRESS_FEATURES: {
            auto* source = reinterpret_cast<const VkPhysicalDeviceBufferDeviceAddressFeatures*>(node);
            RESOWOLUTION_FOLD(bufferDeviceAddress);
            RESOWOLUTION_FOLD(bufferDeviceAddressCaptureReplay);
            RESOWOLUTION_FOLD(bufferDeviceAddressMultiDevice);
            break;
        }
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_MEMORY_MODEL_FEATURES: {
            auto* source = reinterpret_cast<const VkPhysicalDeviceVulkanMemoryModelFeatures*>(node);
            RESOWOLUTION_FOLD(vulkanMemoryModel);
            RESOWOLUTION_FOLD(vulkanMemoryModelDeviceScope);
            RESOWOLUTION_FOLD(vulkanMemoryModelAvailabilityVisibilityChains);
            break;
        }
        default:
            break;
    }
}

void foldVulkan13(VkPhysicalDeviceVulkan13Features* target, const VkBaseOutStructure* node) {
    switch (node->sType) {
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SYNCHRONIZATION_2_FEATURES: {
            auto* source = reinterpret_cast<const VkPhysicalDeviceSynchronization2Features*>(node);
            RESOWOLUTION_FOLD(synchronization2);
            break;
        }
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_DYNAMIC_RENDERING_FEATURES: {
            auto* source = reinterpret_cast<const VkPhysicalDeviceDynamicRenderingFeatures*>(node);
            RESOWOLUTION_FOLD(dynamicRendering);
            break;
        }
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_MAINTENANCE_4_FEATURES: {
            auto* source = reinterpret_cast<const VkPhysicalDeviceMaintenance4Features*>(node);
            RESOWOLUTION_FOLD(maintenance4);
            break;
        }
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_INTEGER_DOT_PRODUCT_FEATURES: {
            auto* source = reinterpret_cast<const VkPhysicalDeviceShaderIntegerDotProductFeatures*>(node);
            RESOWOLUTION_FOLD(shaderIntegerDotProduct);
            break;
        }
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_DEMOTE_TO_HELPER_INVOCATION_FEATURES: {
            auto* source = reinterpret_cast<const VkPhysicalDeviceShaderDemoteToHelperInvocationFeatures*>(node);
            RESOWOLUTION_FOLD(shaderDemoteToHelperInvocation);
            break;
        }
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SUBGROUP_SIZE_CONTROL_FEATURES: {
            auto* source = reinterpret_cast<const VkPhysicalDeviceSubgroupSizeControlFeatures*>(node);
            RESOWOLUTION_FOLD(subgroupSizeControl);
            RESOWOLUTION_FOLD(computeFullSubgroups);
            break;
        }
        default:
            break;
    }
}

#undef RESOWOLUTION_FOLD

void foldIntoCore(VkBaseOutStructure* core, const VkBaseOutStructure* node) {
    switch (core->sType) {
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_1_FEATURES:
            foldVulkan11(reinterpret_cast<VkPhysicalDeviceVulkan11Features*>(core), node);
            break;
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_2_FEATURES:
            foldVulkan12(reinterpret_cast<VkPhysicalDeviceVulkan12Features*>(core), node);
            break;
        case VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_3_FEATURES:
            foldVulkan13(reinterpret_cast<VkPhysicalDeviceVulkan13Features*>(core), node);
            break;
        default:
            break;
    }
}
}

void appendUnique(std::vector<std::string>& into, const std::string& name) {
    for (const std::string& existing : into) {
        if (existing == name) {
            return;
        }
    }
    into.push_back(name);
}

const VkDeviceCreateInfo* mergeDeviceCreateInfo(const VkDeviceCreateInfo& original, const std::vector<DeviceRequirements>& requirements, std::string& error) {
    auto patch = std::make_unique<DevicePatch>();
    patch->info = original;

    for (uint32_t i = 0; i < original.enabledExtensionCount; i++) {
        appendUnique(patch->extensionNames, original.ppEnabledExtensionNames[i]);
    }
    for (const DeviceRequirements& requirement : requirements) {
        for (const std::string& extension : requirement.extensions) {
            appendUnique(patch->extensionNames, extension);
        }
    }
    for (const std::string& name : patch->extensionNames) {
        patch->extensionPointers.push_back(name.c_str());
    }
    patch->info.enabledExtensionCount = static_cast<uint32_t>(patch->extensionPointers.size());
    patch->info.ppEnabledExtensionNames = patch->extensionPointers.empty() ? nullptr : patch->extensionPointers.data();

    auto copy = [&patch](const VkBaseInStructure* node, size_t size) {
        auto storage = std::make_unique<uint64_t[]>((size + sizeof(uint64_t) - 1) / sizeof(uint64_t));
        std::memcpy(storage.get(), node, size);
        auto* result = reinterpret_cast<VkBaseOutStructure*>(storage.get());
        patch->structs.push_back(std::move(storage));
        return result;
    };

    bool originalCopyable = true;
    for (auto node = static_cast<const VkBaseInStructure*>(original.pNext); node != nullptr; node = node->pNext) {
        originalCopyable = originalCopyable && featureStructSize(node->sType) != 0;
    }

    std::vector<VkBaseOutStructure*> chain;
    std::vector<VkStructureType> keptTypes;
    const void* keptTail = nullptr;
    if (originalCopyable) {
        for (auto node = static_cast<const VkBaseInStructure*>(original.pNext); node != nullptr; node = node->pNext) {
            chain.push_back(copy(node, featureStructSize(node->sType)));
        }
    } else {
        keptTail = original.pNext;
        for (auto node = static_cast<const VkBaseInStructure*>(original.pNext); node != nullptr; node = node->pNext) {
            keptTypes.push_back(node->sType);
        }
    }

    auto findCopy = [&chain](VkStructureType type) -> VkBaseOutStructure* {
        for (VkBaseOutStructure* node : chain) {
            if (node->sType == type) {
                return node;
            }
        }
        return nullptr;
    };
    auto isKept = [&keptTypes](VkStructureType type) {
        for (VkStructureType kept : keptTypes) {
            if (kept == type) {
                return true;
            }
        }
        return false;
    };

    for (const DeviceRequirements& requirement : requirements) {
        for (auto node = static_cast<const VkBaseInStructure*>(requirement.featureChain); node != nullptr; node = node->pNext) {
            if (isKept(node->sType)) {
                continue;
            }
            size_t size = featureStructSize(node->sType);
            if (size == 0) {
                error = "An upscaler asked for an unsupported Vulkan feature structure (type " + std::to_string(static_cast<int>(node->sType)) + ")";
                return nullptr;
            }
            if (VkBaseOutStructure* existing = findCopy(node->sType)) {
                mergeBooleans(existing, node, sizeof(VkBaseOutStructure), size);
            } else {
                chain.push_back(copy(node, size));
            }
        }
    }

    if (original.pEnabledFeatures != nullptr) {
        if (VkBaseOutStructure* features2 = findCopy(VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_FEATURES_2)) {
            auto* features = reinterpret_cast<VkPhysicalDeviceFeatures2*>(features2);
            mergeBooleans(&features->features, original.pEnabledFeatures, 0, sizeof(VkPhysicalDeviceFeatures));
            patch->info.pEnabledFeatures = nullptr;
        }
    }

    std::vector<VkBaseOutStructure*> folded;
    for (VkBaseOutStructure* node : chain) {
        VkStructureType coreType = coreFeatureStruct(node->sType);
        VkBaseOutStructure* core = coreType == VK_STRUCTURE_TYPE_MAX_ENUM ? nullptr : findCopy(coreType);
        if (core != nullptr) {
            foldIntoCore(core, node);
        } else {
            folded.push_back(node);
        }
    }
    chain = std::move(folded);

    for (size_t i = 0; i < chain.size(); i++) {
        chain[i]->pNext = i + 1 < chain.size() ? chain[i + 1] : static_cast<VkBaseOutStructure*>(const_cast<void*>(keptTail));
    }
    patch->info.pNext = chain.empty() ? keptTail : chain.front();

    std::lock_guard<std::mutex> lock(devicePatchMutex);
    devicePatch = std::move(patch);
    return &devicePatch->info;
}

}
