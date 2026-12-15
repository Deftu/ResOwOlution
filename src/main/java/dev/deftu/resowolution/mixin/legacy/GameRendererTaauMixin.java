package dev.deftu.resowolution.mixin.legacy;

import org.spongepowered.asm.mixin.Mixin;

//? if >=1.21 {
import net.minecraft.client.renderer.GameRenderer;
//?} else {
/*import net.minecraft.client.render.GameRenderer;
*///?}

//? if <1.21 {
/*import dev.deftu.resowolution.render.TaauUpscaler;
import dev.deftu.resowolution.render.WorldScaler;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

@Mixin(GameRenderer.class)
public class GameRendererTaauMixin {
    //? if <1.21 {
    /*@Shadow
    private float renderDistance;

    @Inject(
        method = {
            "setupCamera(FI)V",
            "render(IFJ)V",
            "renderClouds(Lnet/minecraft/client/render/world/WorldRenderer;FI)V"
        },
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/util/glu/Project;gluPerspective(FFFF)V", remap = false)
    )
    private void resowolution$jitterProjection(CallbackInfo ci) {
        TaauUpscaler.applyJitter();
    }

    @Inject(method = "render(IFJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;setup(Lnet/minecraft/entity/living/player/PlayerEntity;Z)V"))
    private void resowolution$captureCamera(int anaglyphRenderPass, float tickDelta, long renderTimeLimit, CallbackInfo ci) {
        TaauUpscaler.captureCamera(tickDelta, renderDistance * MathHelper.SQRT_TWO);
    }

    @Inject(method = "render(IFJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;clear(I)V", ordinal = 1))
    private void resowolution$upscaleBeforeHand(CallbackInfo ci) {
        WorldScaler.beforeHand(Minecraft.getInstance().getRenderTarget());
    }
    *///?}
}
