package dev.deftu.resowolution.mixin;

import dev.deftu.resowolution.render.RenderTargets;
import dev.deftu.resowolution.render.WorldScaler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >=1.21 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.renderer.GameRenderer;
//?} else {
/*import net.minecraft.client.renderer.GameRenderer;
import com.mojang.blaze3d.pipeline.RenderTarget;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.injection.ModifyArg;
*///?}

//? if >=26.3 {
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
//?} else if >=1.21.11 {
/*import com.mojang.blaze3d.textures.GpuTexture;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.injection.ModifyArg;
*///?}

//? if =1.21.1 {
/*import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.PostChain;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Shadow;
*///?}

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    //? if >=26.3 {
    @Shadow
    @Final
    private RenderTarget mainRenderTarget;

    @Shadow
    @Final
    private RenderTarget hud3DTarget;
    //?}

    //? if =1.21.1 {
    /*@Shadow
    @Nullable
    private PostChain blurEffect;
    *///?}

    //? if >=26.3 {
    @Inject(method = "render()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel()V"))
    //?} else if >=1.21 {
    /*@Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V"))
    *///?} else {
    /*@Inject(method = "render(FJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;renderWorld(FJ)V"))
    *///?}
    private void resowolution$beginWorld(CallbackInfo ci) {
        WorldScaler.beginWorld(RenderTargets.INSTANCE.mainRenderTarget());
    }

    //? if >=26.3 {
    @Inject(method = "render()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/fog/FogRenderer;endFrame()V"))
    //?} else if >=1.21.11 {
    /*@Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/fog/FogRenderer;endFrame()V"))
    *///?} else if >=1.21 {
    /*@Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;bindWrite(Z)V", ordinal = 0))
    *///?} else {
    /*@Inject(method = "render(FJ)V", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/GameRenderer;lastWorldRenderTime:J", opcode = Opcodes.PUTFIELD, ordinal = 0))
    *///?}
    private void resowolution$endWorld(CallbackInfo ci) {
        WorldScaler.endWorld(RenderTargets.INSTANCE.mainRenderTarget());
    }

    //? if >=26.3 {
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;render3dHud(Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lnet/minecraft/client/renderer/state/OptionsRenderState;Z)V"))
    private void resowolution$upscaleBeforeHud(CallbackInfo ci, @Local(name = "consistentDepthRequired") boolean consistentDepthRequired) {
        WorldScaler.beforeHand(mainRenderTarget);
        if (consistentDepthRequired && (hud3DTarget.width != mainRenderTarget.width || hud3DTarget.height != mainRenderTarget.height)) {
            RenderTargets.INSTANCE.resize(hud3DTarget, mainRenderTarget.width, mainRenderTarget.height);
        }
    }
    //?} else if >=1.21.11 {
    /*@ModifyArg(method = "renderLevel", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/CommandEncoder;clearDepthTexture(Lcom/mojang/blaze3d/textures/GpuTexture;D)V", ordinal = 0), index = 0)
    private @Nullable GpuTexture resowolution$upscaleBeforeHand(GpuTexture depthTexture) {
        RenderTarget main = RenderTargets.INSTANCE.mainRenderTarget();
        boolean swapped = WorldScaler.isSwapped();
        WorldScaler.beforeHand(main);
        return swapped && !WorldScaler.isSwapped() ? main.getDepthTexture() : depthTexture;
    }
    *///?} else if >=1.21 {
    /*@Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;clear(IZ)V", ordinal = 0))
    private void resowolution$upscaleBeforeHand(CallbackInfo ci) {
        WorldScaler.beforeHand(RenderTargets.INSTANCE.mainRenderTarget());
    }
    *///?}

    //? if >=26.3 {
    // The main target itself keeps its full size.
    @SuppressWarnings("ReferenceEquality")
    @WrapOperation(method = "resize", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;resize(II)V"))
    private void resowolution$scaleWorldTargets(RenderTarget target, int width, int height, Operation<Void> original) {
        if (target == mainRenderTarget) {
            original.call(target, width, height);
        } else {
            original.call(target, WorldScaler.scaled(width), WorldScaler.scaled(height));
        }
    }
    //?}

    //? if =1.21.1 {
    /*@WrapOperation(method = "resize", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;resize(II)V"))
    private void resowolution$scaleLevelTargets(LevelRenderer levelRenderer, int width, int height, Operation<Void> original) {
        original.call(levelRenderer, WorldScaler.scaled(width), WorldScaler.scaled(height));
    }
    *///?}

    //? if =1.21.1 {
    /*// The blur chain itself runs after upscaling, at full size.
    @SuppressWarnings("ReferenceEquality")
    @WrapOperation(method = "resize", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/PostChain;resize(II)V"))
    private void resowolution$scalePostEffect(PostChain chain, int width, int height, Operation<Void> original) {
        if (chain == blurEffect) {
            original.call(chain, width, height);
        } else {
            original.call(chain, WorldScaler.scaled(width), WorldScaler.scaled(height));
        }
    }
    *///?}

    //? if <1.21 {
    /*@ModifyArg(method = "render(IFJ)V", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/GlStateManager;viewport(IIII)V"), index = 2)
    private int resowolution$scaleViewportWidth(int width) {
        return WorldScaler.isSwapped() ? WorldScaler.scaled(width) : width;
    }

    @ModifyArg(method = "render(IFJ)V", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/GlStateManager;viewport(IIII)V"), index = 3)
    private int resowolution$scaleViewportHeight(int height) {
        return WorldScaler.isSwapped() ? WorldScaler.scaled(height) : height;
    }
    *///?}
}
