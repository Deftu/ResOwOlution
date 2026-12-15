package dev.deftu.resowolution.mixin.vulkanmod;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

//? if =1.21.11 {
/*import com.llamalad7.mixinextras.sugar.Local;
import dev.deftu.resowolution.temporal.vulkanmod.VulkanModVulkan;
import net.vulkanmod.vulkan.device.DeviceManager;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
*///?}

@Pseudo
@Mixin(targets = "net.vulkanmod.vulkan.framebuffer.SwapChain", remap = false)
public class VulkanModSwapChainMixin {
    //? if =1.21.11 {
    /*@ModifyArg(method = "createSwapChain", at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VkSwapchainCreateInfoKHR;imageUsage(I)Lorg/lwjgl/vulkan/VkSwapchainCreateInfoKHR;"), remap = false)
    private int resowolution$allowUpscalerCopy(int usage, @Local DeviceManager.SurfaceProperties surfaceProperties) {
        return VulkanModVulkan.swapchainUsage(usage, surfaceProperties.capabilities.supportedUsageFlags());
    }
    *///?}
}
