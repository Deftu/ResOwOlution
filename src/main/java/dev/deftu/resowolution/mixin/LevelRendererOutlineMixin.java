package dev.deftu.resowolution.mixin;

//? if >=1.21 {
import org.spongepowered.asm.mixin.Mixin;

//? if >=1.21.11 {
import com.mojang.blaze3d.pipeline.RenderTarget;
import dev.deftu.resowolution.render.WorldScaler;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
//?} else {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.Window;
import dev.deftu.resowolution.render.WorldScaler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.PostChain;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
*///?}

//? if >=26.3 {
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?} else if >=26.2 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
*///?}

//? if >=26.2 {
import dev.deftu.resowolution.render.OutlineProjection;
import org.spongepowered.asm.mixin.Final;
//?} else if >=1.21.11 {
/*import org.jetbrains.annotations.Nullable;
*///?}

@Mixin(LevelRenderer.class)
public class LevelRendererOutlineMixin {
    //? if >=26.3 {
    @Shadow
    private boolean currentFrameRendersEntityOutline;
    //?}

    //? if >=26.2 {
    @Shadow
    @Final
    private RenderTarget entityOutlineTarget;
    //?} else if >=1.21.11 {
    /*@Shadow
    @Nullable
    private RenderTarget entityOutlineTarget;
    *///?}

    //? if >=26.2 {
    @ModifyArg(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/PostChain;addToFrame(Lcom/mojang/blaze3d/framegraph/FrameGraphBuilder;IILnet/minecraft/client/renderer/PostChain$TargetBundle;)V", ordinal = 0), index = 1)
    //?} else if >=1.21.11 {
    /*@ModifyArg(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/PostChain;addToFrame(Lcom/mojang/blaze3d/framegraph/FrameGraphBuilder;IILnet/minecraft/client/renderer/PostChain$TargetBundle;)V", ordinal = 0), index = 1)
    *///?}
    //? if >=1.21.11 {
    private int resowolution$outlineChainWidth(int width) {
        return WorldScaler.isSwapped() && entityOutlineTarget != null ? entityOutlineTarget.width : width;
    }
    //?}

    //? if >=26.2 {
    @ModifyArg(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/PostChain;addToFrame(Lcom/mojang/blaze3d/framegraph/FrameGraphBuilder;IILnet/minecraft/client/renderer/PostChain$TargetBundle;)V", ordinal = 0), index = 2)
    //?} else if >=1.21.11 {
    /*@ModifyArg(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/PostChain;addToFrame(Lcom/mojang/blaze3d/framegraph/FrameGraphBuilder;IILnet/minecraft/client/renderer/PostChain$TargetBundle;)V", ordinal = 0), index = 2)
    *///?}
    //? if >=1.21.11 {
    private int resowolution$outlineChainHeight(int height) {
        return WorldScaler.isSwapped() && entityOutlineTarget != null ? entityOutlineTarget.height : height;
    }
    //?}

    //? if >=26.3 {
    @Inject(method = "executeOutline", at = @At("HEAD"))
    private void resowolution$unjitterOutline(CallbackInfo ci) {
        if (currentFrameRendersEntityOutline) OutlineProjection.begin();
    }

    @Inject(method = "executeOutline", at = @At("RETURN"))
    private void resowolution$restoreOutlineProjection(CallbackInfo ci) {
        OutlineProjection.end();
    }
    //?} else if >=26.2 {
    /*@WrapOperation(method = "lambda$addMainPass$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;executeOutline()V"))
    private void resowolution$unjitterOutline(FeatureRenderDispatcher.PreparedFrame frame, Operation<Void> original) {
        OutlineProjection.begin();
        original.call(frame);
        OutlineProjection.end();
    }
    *///?}

    //? if =1.21.1 {
    /*@Shadow
    @Nullable
    private PostChain entityEffect;

    // The outline chain itself draws to the full-size window target.
    @SuppressWarnings("ReferenceEquality")
    @WrapOperation(method = "resize", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/PostChain;resize(II)V"))
    private void resowolution$keepOutlineChainFullSize(PostChain chain, int width, int height, Operation<Void> original) {
        if (chain == entityEffect) {
            Window window = Minecraft.getInstance().getWindow();
            original.call(chain, window.getWidth(), window.getHeight());
        } else {
            original.call(chain, width, height);
        }
    }

    // The full-size outline pass leaves its viewport set, so the scaled world target must reset it.
    @ModifyArg(method = "renderLevel", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;bindWrite(Z)V"))
    private boolean resowolution$restoreWorldViewport(boolean setViewport) {
        return setViewport || WorldScaler.isSwapped();
    }
    *///?}
}
//?}
