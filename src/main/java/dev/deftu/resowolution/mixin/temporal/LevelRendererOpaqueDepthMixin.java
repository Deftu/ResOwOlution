package dev.deftu.resowolution.mixin.temporal;

//? if >=1.21 {
import dev.deftu.resowolution.render.EntityMotion;
import dev.deftu.resowolution.render.OpaqueDepth;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >=26.3 {
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.frontend.FrontendRenderPass;
import net.minecraft.client.renderer.LevelTargetBundle;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
//?}

//? if >=26.4 {
/*import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.renderer.RenderPassLayouts;
*///?}

//? if >=1.21.11 && <26.1 {
/*import org.objectweb.asm.Opcodes;
*///?}

@Mixin(LevelRenderer.class)
public class LevelRendererOpaqueDepthMixin {
    //? if >=26.3 {
    @Shadow
    @Final
    private LevelTargetBundle targets;

    @Unique
    private static @Nullable RenderPass resowolution$resumedMain;

    @Unique
    private static @Nullable RenderPass resowolution$closedMain;

    @Unique
    private static void resowolution$closeResumedMain() {
        if (resowolution$resumedMain != null) {
            resowolution$resumedMain.close();
            resowolution$resumedMain = null;
        }

        resowolution$closedMain = null;
    }

    // Other mods (Polydium) also close the main pass and write their reopened one back into the local. Keep a
    // pass they reopened; swap a closed one for ours; open a fresh one if ours was closed too.
    @SuppressWarnings("ReferenceEquality")
    @Unique
    private RenderPass resowolution$currentMain(RenderPass renderPass) {
        RenderPass resumed = resowolution$resumedMain;
        RenderPass current = resumed != null && (renderPass == resowolution$closedMain || resowolution$isClosed(renderPass))
                ? resumed
                : renderPass;
        return resowolution$isClosed(current) ? resowolution$reopenMain(current) : current;
    }

    @Unique
    private static boolean resowolution$isClosed(RenderPass pass) {
        return pass instanceof FrontendRenderPass frontend && frontend.isClosed;
    }

    // The caller has already closed the pass it hands in.
    @SuppressWarnings("ReferenceEquality")
    @Unique
    private RenderPass resowolution$reopenMain(RenderPass closed) {
        RenderPass previous = resowolution$resumedMain;
        resowolution$closedMain = closed;
        RenderPass reopened = resowolution$openMainPass();
        resowolution$resumedMain = reopened;
        if (previous != null && previous != closed) {
            previous.close();
        }

        return reopened;
    }

    @Unique
    private RenderPass resowolution$openMainPass() {
        RenderTarget mainTarget = targets.main.get();
        //? if >=26.4 {
        /*RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Main", RenderPassLayouts.COLOR_DEPTH, Objects.requireNonNull(mainTarget.getColorTextureView()), Optional.empty(), mainTarget.getDepthTextureView(), OptionalDouble.empty());
        *///?} else {
        RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Main", Objects.requireNonNull(mainTarget.getColorTextureView()), Optional.empty(), mainTarget.getDepthTextureView(), OptionalDouble.empty());
        //?}
        RenderSystem.bindDefaultUniforms(pass);
        //? if >=26.4 {
        /*pass.setUniform("WaterMaskSampler", targets.waterMask.get().getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
        *///?}
        return pass;
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void resowolution$closeStaleMainPass(CallbackInfo ci) {
        resowolution$closeResumedMain();
    }

    @Inject(method = "executeOit", at = @At("HEAD"))
    private void resowolution$captureBeforeOit(CallbackInfo ci) {
        resowolution$closeResumedMain();
        OpaqueDepth.capture();
    }

    // The depth copy needs the main pass closed.
    @ModifyArg(method = "executeSolid", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;executeSolid(Lcom/mojang/renderpearl/api/commands/RenderPass;)V"), index = 0)
    private RenderPass resowolution$capturePreEntityDepth(RenderPass renderPass) {
        if (!EntityMotion.isDepthPending()) {
            return renderPass;
        }

        renderPass.close();
        EntityMotion.capturePreEntityDepth();
        return resowolution$reopenMain(renderPass);
    }

    //? if >=26.4 {
    /*@ModifyArg(method = "lambda$addMainPass$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;blitSky(Lcom/mojang/renderpearl/api/commands/RenderPass;Lcom/mojang/renderpearl/api/textures/GpuSampler;)V"), index = 0)
    private RenderPass resowolution$blitSkyIntoResumedPass(RenderPass renderPass) {
        return resowolution$currentMain(renderPass);
    }

    @ModifyArg(method = "lambda$addMainPass$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;executeClassicTransparency(Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender$ImprovedFogTextures;Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;Lcom/mojang/renderpearl/api/commands/RenderPass;Z)V"), index = 3)
    *///?} else {
    @ModifyArg(method = "lambda$addMainPass$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;executeClassicTransparency(Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;Lcom/mojang/renderpearl/api/commands/RenderPass;)V"), index = 2)
    //?}
    private RenderPass resowolution$captureBeforeTransparency(RenderPass renderPass) {
        RenderPass current = resowolution$currentMain(renderPass);
        if (!OpaqueDepth.isPending()) {
            return current;
        }

        current.close();
        OpaqueDepth.capture();
        return resowolution$reopenMain(current);
    }

    //? if >=26.4 {
    /*@Inject(method = "lambda$addMainPass$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;executeClassicTransparency(Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender$ImprovedFogTextures;Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;Lcom/mojang/renderpearl/api/commands/RenderPass;Z)V", shift = At.Shift.AFTER))
    *///?} else {
    @Inject(method = "lambda$addMainPass$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;executeClassicTransparency(Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;Lcom/mojang/renderpearl/api/commands/RenderPass;)V", shift = At.Shift.AFTER))
    //?}
    private void resowolution$closeAfterTransparency(CallbackInfo ci) {
        resowolution$closeResumedMain();
    }
    //?}

    //? if >=26.2 && <26.3 {
    /*@Inject(method = "lambda$addMainPass$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;executeSolid()V"))
    *///?} else if >=26.1 && <26.2 {
    /*@Inject(method = "lambda$addMainPass$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher;renderSolidFeatures()V"))
    *///?} else if >=1.21.11 && <26.1 {
    /*@Inject(method = "method_62214", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher;renderAllFeatures()V"))
    *///?} else if >=1.21 && <1.21.11 {
    /*@Inject(method = "renderLevel", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V", args = "ldc=entities"))
    *///?}
    //? if >=1.21 && <26.3 {
    /*private void resowolution$capturePreEntityDepth(CallbackInfo ci) {
        EntityMotion.capturePreEntityDepth();
    }
    *///?}

    //? if >=26.2 && <26.3 {
    /*@Inject(method = "lambda$addMainPass$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;executeTranslucent()V"))
    *///?} else if >=26.1 && <26.2 {
    /*@Inject(method = "lambda$addMainPass$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher;renderTranslucentFeatures()V"))
    *///?} else if >=1.21.11 && <26.1 {
    /*@Inject(method = "method_62214", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/chunk/ChunkSectionLayerGroup;TRANSLUCENT:Lnet/minecraft/client/renderer/chunk/ChunkSectionLayerGroup;", opcode = Opcodes.GETSTATIC))
    *///?} else if >=1.21 && <1.21.11 {
    /*@Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderType;translucent()Lnet/minecraft/client/renderer/RenderType;"))
    *///?}
    //? if >=1.21 && <26.3 {
    /*private void resowolution$captureBeforeTranslucent(CallbackInfo ci) {
        OpaqueDepth.capture();
    }
    *///?}
}
//?}
