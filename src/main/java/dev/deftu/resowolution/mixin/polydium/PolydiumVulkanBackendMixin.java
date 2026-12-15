package dev.deftu.resowolution.mixin.polydium;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

//? if >=1.21.11 && <26.2 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.deftu.resowolution.temporal.VulkanUpscalerPatch;
import org.lwjgl.PointerBuffer;
import org.lwjgl.vulkan.VkDeviceCreateInfo;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.spongepowered.asm.mixin.injection.At;
*///?}

@Pseudo
@Mixin(targets = "org.polyfrost.polydium.vulkan.VulkanBackend", remap = false)
public class PolydiumVulkanBackendMixin {
    //? if >=1.21.11 && <26.2 {
    /*@WrapOperation(method = "createDevice(Ljava/util/Collection;Lorg/polyfrost/polydium/vulkan/VulkanPhysicalDevice;Ljava/util/Set;)Lorg/lwjgl/vulkan/VkDevice;", at = @At(value = "INVOKE", target = "Lorg/polyfrost/polydium/vulkan/SlipstreamMac;createDevice(Lorg/lwjgl/vulkan/VkPhysicalDevice;Lorg/lwjgl/vulkan/VkDeviceCreateInfo;Lorg/lwjgl/PointerBuffer;)I"), remap = false)
    private static int resowolution$patchDeviceCreateInfo(VkPhysicalDevice physicalDevice, VkDeviceCreateInfo createInfo, PointerBuffer device, Operation<Integer> original) {
        return original.call(physicalDevice, VulkanUpscalerPatch.patchDeviceCreateInfo(physicalDevice, createInfo), device);
    }
    *///?}
}
