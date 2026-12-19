package dev.deftu.resowolution.mixin.legacy;

//? if <1.21 {
/*import dev.deftu.resowolution.render.TaauUpscaler;
import dev.deftu.resowolution.render.WorldScaler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererTaauMixin {
    @Shadow
    private float renderDistance;

    @Inject(
        method = {
            "setupCamera(FI)V",
            "render(IFJ)V",
            "renderClouds(Lnet/minecraft/client/renderer/LevelRenderer;FI)V"
        },
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/util/glu/Project;gluPerspective(FFFF)V", remap = false)
    )
    private void resowolution$jitterProjection(CallbackInfo ci) {
        TaauUpscaler.applyJitter();
    }

    @Inject(method = "render(IFJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setup(Lnet/minecraft/world/entity/player/Player;Z)V"))
    private void resowolution$captureCamera(int anaglyphRenderPass, float tickDelta, long renderTimeLimit, CallbackInfo ci) {
        TaauUpscaler.captureCamera(tickDelta, renderDistance * Mth.SQRT_TWO);
    }

    @Inject(method = "render(IFJ)V", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/GlStateManager;clear(I)V", ordinal = 1))
    private void resowolution$upscaleBeforeHand(CallbackInfo ci) {
        WorldScaler.beforeHand(Minecraft.getInstance().getMainRenderTarget());
    }
}
*///?}
