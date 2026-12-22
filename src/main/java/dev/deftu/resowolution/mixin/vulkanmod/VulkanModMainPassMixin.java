package dev.deftu.resowolution.mixin.vulkanmod;

//? if =1.21.11 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import dev.deftu.resowolution.temporal.vulkanmod.VulkanModTargets;
import dev.deftu.resowolution.temporal.vulkanmod.VulkanModVulkan;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.vulkanmod.vulkan.pass.DefaultMainPass", priority = 1100, remap = false)
public class VulkanModMainPassMixin {
    @ModifyReturnValue(method = "getColorAttachment", at = @At("RETURN"), remap = false)
    private @Nullable GpuTexture resowolution$worldColor(@Nullable GpuTexture original) {
        return VulkanModTargets.color(original);
    }

    @ModifyReturnValue(method = "getColorAttachmentView", at = @At("RETURN"), remap = false)
    private @Nullable GpuTextureView resowolution$worldColorView(@Nullable GpuTextureView original) {
        return VulkanModTargets.colorView(original);
    }

    @ModifyReturnValue(method = "getDepthAttachment", at = @At("RETURN"), remap = false)
    private @Nullable GpuTexture resowolution$worldDepth(@Nullable GpuTexture original) {
        return VulkanModTargets.depth(original);
    }

    @Inject(method = "rebindMainTarget", at = @At("HEAD"), cancellable = true, remap = false)
    private void resowolution$bindWorldTarget(CallbackInfo ci) {
        if (VulkanModTargets.isRedirected() && VulkanModVulkan.bindWorldTarget()) ci.cancel();
    }
}
*///?}
