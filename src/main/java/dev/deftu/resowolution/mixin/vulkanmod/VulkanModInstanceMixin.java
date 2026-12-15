package dev.deftu.resowolution.mixin.vulkanmod;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

//? if =1.21.11 {
/*import dev.deftu.resowolution.temporal.vulkanmod.VulkanModVulkan;
import org.lwjgl.PointerBuffer;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
*///?}

@Pseudo
@Mixin(targets = "net.vulkanmod.vulkan.Vulkan", remap = false)
public class VulkanModInstanceMixin {
    //? if =1.21.11 {
    /*@ModifyArg(method = "createInstance", at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VkInstanceCreateInfo;ppEnabledExtensionNames(Lorg/lwjgl/PointerBuffer;)Lorg/lwjgl/vulkan/VkInstanceCreateInfo;"), remap = false)
    private static PointerBuffer resowolution$enableUpscalerExtensions(PointerBuffer extensions) {
        return VulkanModVulkan.withUpscalerInstanceExtensions(extensions);
    }
    *///?}
}
