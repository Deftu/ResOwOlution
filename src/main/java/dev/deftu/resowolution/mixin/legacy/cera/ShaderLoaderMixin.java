package dev.deftu.resowolution.mixin.legacy.cera;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

//? if <1.21 {
/*import dev.deftu.resowolution.compat.CeraCompat;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

@Pseudo
@Mixin(targets = "com.ventooth.swansong.shader.loader.ShaderLoader", remap = false)
public class ShaderLoaderMixin {
    //? if <1.21 {
    /*@Unique
    private boolean resowolution$mainPack;

    @Inject(method = "load", at = @At("HEAD"), remap = false)
    private void resowolution$trackMainPack(@Coerce Object report, CallbackInfo ci) {
        resowolution$mainPack = report != null;
    }

    @Inject(method = "parseShadersProperties", at = @At("HEAD"), remap = false)
    private void resowolution$forcePackOptions(CallbackInfo ci) {
        CeraCompat.onOptionsParsed(this, resowolution$mainPack);
    }
    *///?}
}
