package dev.deftu.resowolution.mixin;

//? if >=1.21 && <26.2 {
/*import dev.deftu.resowolution.render.OutlineProjection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >=1.21.11 && <26.2 {
/^import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderPass;
import net.minecraft.client.renderer.rendertype.RenderType;
^///?} else {
import net.minecraft.client.renderer.RenderType;
//?}

@Mixin(RenderType.class)
public class RenderTypeOutlineMixin {
    @Shadow
    public boolean isOutline() {
        throw new AssertionError();
    }

    //? if >=1.21.11 && <26.2 {
    /^@Inject(method = "draw", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;bindDefaultUniforms(Lcom/mojang/blaze3d/systems/RenderPass;)V", shift = At.Shift.AFTER))
    private void resowolution$unjitterOutline(CallbackInfo ci, @Local RenderPass renderPass) {
        if (!isOutline()) return;
        GpuBufferSlice slice = OutlineProjection.slice();
        if (slice != null) renderPass.setUniform("Projection", slice);
    }
    ^///?} else {
    @Inject(method = "draw", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderType;setupRenderState()V", shift = At.Shift.AFTER))
    private void resowolution$beginOutlineDraw(CallbackInfo ci) {
        if (isOutline()) OutlineProjection.beginDraw();
    }

    @Inject(method = "draw", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderType;clearRenderState()V", shift = At.Shift.AFTER))
    private void resowolution$endOutlineDraw(CallbackInfo ci) {
        if (isOutline()) OutlineProjection.endDraw();
    }
    //?}
}
*///?}
