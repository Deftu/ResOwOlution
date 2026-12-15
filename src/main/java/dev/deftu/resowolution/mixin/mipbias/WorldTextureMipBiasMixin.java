package dev.deftu.resowolution.mixin.mipbias;

import org.spongepowered.asm.mixin.Mixin;

//? if <1.21.11 {
/*import dev.deftu.resowolution.render.MipBias;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

//? if >=1.21 {
import net.minecraft.client.renderer.LevelRenderer;
//?} else {
/*import net.minecraft.client.render.GameRenderer;
*///?}

// The bias sits on the block atlas, which the GUI also draws from, so it must come off before the hand and GUI.
//? if >=1.21 {
@Mixin(LevelRenderer.class)
//?} else {
/*@Mixin(GameRenderer.class)
*///?}
public class WorldTextureMipBiasMixin {
    //? if <1.21.11 {
    /*//? if >=1.21 {
    /^@Inject(method = "renderLevel", at = @At("HEAD"))
    ^///?} else {
    /^@Inject(method = "render(IFJ)V", at = @At("HEAD"))
    ^///?}
    private void resowolution$biasWorldTextures(CallbackInfo ci) {
        MipBias.beginLegacyWorld();
    }

    //? if >=1.21 {
    /^@Inject(method = "renderLevel", at = @At("RETURN"))
    ^///?} else {
    /^@Inject(method = "render(IFJ)V", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V", args = "ldc=hand"))
    ^///?}
    private void resowolution$restoreWorldTextures(CallbackInfo ci) {
        MipBias.endLegacyWorld();
    }
    *///?}
}
