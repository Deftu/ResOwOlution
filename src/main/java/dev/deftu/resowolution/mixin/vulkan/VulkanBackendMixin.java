package dev.deftu.resowolution.mixin.vulkan;

import org.spongepowered.asm.mixin.Mixin;

//? if >=26.2 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.deftu.resowolution.temporal.VulkanUpscalerPatch;
import org.lwjgl.PointerBuffer;
import org.lwjgl.vulkan.VkAllocationCallbacks;
import org.lwjgl.vulkan.VkDeviceCreateInfo;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.spongepowered.asm.mixin.injection.At;
//?}

//? if >=26.3 {
import com.mojang.renderpearl.backend.vulkan.VulkanBackend;
//?} else if >=26.2 {
/*import com.mojang.blaze3d.vulkan.VulkanBackend;
*///?} else {
/*import net.minecraft.client.Minecraft;
*///?}

//? if >=26.2 {
@Mixin(VulkanBackend.class)
//?} else {
/*@Mixin(Minecraft.class)
*///?}
public class VulkanBackendMixin {
    //? if >=26.2 {
    //? if >=26.3 {
    @WrapOperation(method = "createDevice(Lcom/mojang/renderpearl/backend/vulkan/init/FeatureSet;Lcom/mojang/renderpearl/backend/vulkan/VulkanPhysicalDevice;)Lorg/lwjgl/vulkan/VkDevice;", at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VK12;vkCreateDevice(Lorg/lwjgl/vulkan/VkPhysicalDevice;Lorg/lwjgl/vulkan/VkDeviceCreateInfo;Lorg/lwjgl/vulkan/VkAllocationCallbacks;Lorg/lwjgl/PointerBuffer;)I"))
    //?} else {
    /*@WrapOperation(method = "createDevice(Ljava/util/Collection;Lcom/mojang/blaze3d/vulkan/VulkanPhysicalDevice;Ljava/util/Set;)Lorg/lwjgl/vulkan/VkDevice;", at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VK12;vkCreateDevice(Lorg/lwjgl/vulkan/VkPhysicalDevice;Lorg/lwjgl/vulkan/VkDeviceCreateInfo;Lorg/lwjgl/vulkan/VkAllocationCallbacks;Lorg/lwjgl/PointerBuffer;)I"))
    *///?}
    private static int resowolution$patchDeviceCreateInfo(VkPhysicalDevice physicalDevice, VkDeviceCreateInfo createInfo, VkAllocationCallbacks allocator, PointerBuffer device, Operation<Integer> original) {
        return original.call(physicalDevice, VulkanUpscalerPatch.patchDeviceCreateInfo(physicalDevice, createInfo), allocator, device);
    }
    //?}
}
