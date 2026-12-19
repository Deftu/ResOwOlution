package dev.deftu.resowolution.mixin.mipbias;

//? if >=26.2 {
import dev.deftu.resowolution.render.MipBias;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

//? if >=26.3 {
import com.mojang.renderpearl.backend.vulkan.VulkanGpuSampler;
//?} else {
/*import com.mojang.blaze3d.vulkan.VulkanGpuSampler;
*///?}

@Mixin(VulkanGpuSampler.class)
public class VulkanSamplerMipBiasMixin {
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VkSamplerCreateInfo;mipLodBias(F)Lorg/lwjgl/vulkan/VkSamplerCreateInfo;"), index = 0)
    private float resowolution$applyMipBias(float bias) {
        return bias + MipBias.pendingSamplerBias;
    }
}
//?}
