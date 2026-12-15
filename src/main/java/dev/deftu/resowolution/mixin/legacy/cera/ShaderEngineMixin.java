package dev.deftu.resowolution.mixin.legacy.cera;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

//? if <1.21 {
/*import dev.deftu.resowolution.compat.CeraCompat;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
*///?}

@Pseudo
@Mixin(targets = "com.ventooth.swansong.shader.ShaderEngine", remap = false)
public abstract class ShaderEngineMixin {
    //? if <1.21 {
    /*@Shadow(remap = false)
    public abstract boolean isInitializedImpl();

    @Shadow(remap = false)
    public abstract void scheduleShaderPackReload();

    @Inject(method = "beginRenderAll", at = @At("RETURN"), remap = false)
    private void resowolution$trackFrame(CallbackInfo ci) {
        if (CeraCompat.onBeginRenderAll(isInitializedImpl())) {
            scheduleShaderPackReload();
        }
    }

    @Inject(method = "doShaderPackReload", at = @At("HEAD"), remap = false)
    private void resowolution$awaitOptionsRestore(CallbackInfoReturnable<Boolean> cir) {
        CeraCompat.awaitOptionsRestore();
    }

    @Inject(method = "renderFinal", at = @At("HEAD"), remap = false)
    private void resowolution$redirectFinal(CallbackInfo ci) {
        CeraCompat.beginFinal(this);
    }

    @Inject(
        method = "renderFinal",
        at = @At(value = "INVOKE", target = "Lcom/ventooth/swansong/shader/HostRenderer;bindMainFramebuffer(Z)V", shift = At.Shift.AFTER, remap = false),
        remap = false
    )
    private void resowolution$redirectBlit(CallbackInfo ci) {
        CeraCompat.bindFinalTarget();
    }

    @Inject(method = "renderFinal", at = @At("RETURN"), remap = false)
    private void resowolution$upscaleFinal(CallbackInfo ci) {
        CeraCompat.endFinal(this);
    }
    *///?}
}
