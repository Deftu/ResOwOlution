package dev.deftu.resowolution.mixin.vulkanmod;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

//? if =1.21.11 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.deftu.resowolution.temporal.VulkanUpscalerPatch;
import org.lwjgl.PointerBuffer;
import org.lwjgl.vulkan.VkAllocationCallbacks;
import org.lwjgl.vulkan.VkDeviceCreateInfo;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.spongepowered.asm.mixin.injection.At;
*///?}

@Pseudo
@Mixin(targets = "net.vulkanmod.vulkan.device.DeviceManager", remap = false)
public class VulkanModDeviceMixin {
    //? if =1.21.11 {
    /*@WrapOperation(method = "createLogicalDevice", at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VK10;vkCreateDevice(Lorg/lwjgl/vulkan/VkPhysicalDevice;Lorg/lwjgl/vulkan/VkDeviceCreateInfo;Lorg/lwjgl/vulkan/VkAllocationCallbacks;Lorg/lwjgl/PointerBuffer;)I"), remap = false)
    private static int resowolution$patchDeviceCreateInfo(VkPhysicalDevice physicalDevice, VkDeviceCreateInfo createInfo, VkAllocationCallbacks allocator, PointerBuffer device, Operation<Integer> original) {
        return original.call(physicalDevice, VulkanUpscalerPatch.patchDeviceCreateInfo(physicalDevice, createInfo), allocator, device);
    }
    *///?}
}
