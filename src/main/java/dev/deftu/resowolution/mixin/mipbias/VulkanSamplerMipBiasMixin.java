package dev.deftu.resowolution.mixin.mipbias;

import org.spongepowered.asm.mixin.Mixin;

//? if >=26.2 {
import dev.deftu.resowolution.render.MipBias;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
//?}

//? if >=26.3 {
import com.mojang.renderpearl.backend.vulkan.VulkanGpuSampler;
//?} else if >=26.2 {
/*import com.mojang.blaze3d.vulkan.VulkanGpuSampler;
*///?} else {
/*import net.minecraft.client.Minecraft;
*///?}

//? if >=26.2 {
@Mixin(VulkanGpuSampler.class)
//?} else {
/*@Mixin(Minecraft.class)
*///?}
public class VulkanSamplerMipBiasMixin {
    //? if >=26.2 {
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VkSamplerCreateInfo;mipLodBias(F)Lorg/lwjgl/vulkan/VkSamplerCreateInfo;"), index = 0)
    private float resowolution$applyMipBias(float bias) {
        return bias + MipBias.pendingSamplerBias;
    }
    //?}
}
