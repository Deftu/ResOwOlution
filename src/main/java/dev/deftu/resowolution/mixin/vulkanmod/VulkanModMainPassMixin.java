package dev.deftu.resowolution.mixin.vulkanmod;

//? if =1.21.11 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import dev.deftu.resowolution.temporal.vulkanmod.VulkanModTargets;
import dev.deftu.resowolution.temporal.vulkanmod.VulkanModVulkan;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.vulkanmod.vulkan.pass.DefaultMainPass", remap = false)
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

    @WrapMethod(method = "rebindMainTarget", remap = false)
    private void resowolution$bindWorldTarget(Operation<Void> original) {
        if (!VulkanModTargets.isRedirected() || !VulkanModVulkan.bindWorldTarget()) {
            original.call();
        }
    }
}
*///?}
