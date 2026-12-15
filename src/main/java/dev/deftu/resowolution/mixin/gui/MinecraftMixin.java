package dev.deftu.resowolution.mixin.gui;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;

//? if >=1.21 {
import dev.deftu.resowolution.compat.IrisCompat;
import dev.deftu.resowolution.gui.PreciseGuiScale;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

//? if >=1.21.11 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.deftu.resowolution.temporal.TemporalUpscaler;
//?} else if >=1.21 {
/*import org.spongepowered.asm.mixin.injection.ModifyArg;
*///?}

@Mixin(Minecraft.class)
public class MinecraftMixin {
    //? if >=26.1 {
    @ModifyExpressionValue(method = "resizeGui", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;calculateScale(IZ)I"))
    //?} else if >=1.21.11 {
    /*@ModifyExpressionValue(method = "resizeDisplay", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;calculateScale(IZ)I"))
    *///?}
    //? if >=1.21.11 {
    private int resowolution$preciseScale(int original) {
        return PreciseGuiScale.getActive() ? PreciseGuiScale.getVanillaScale() : original;
    }
    //?} else if >=1.21 {
    /*@ModifyArg(method = "resizeDisplay", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;setGuiScale(D)V"))
    private double resowolution$preciseScale(double scale) {
        return PreciseGuiScale.getActive() ? PreciseGuiScale.getScale() : scale;
    }
    *///?}

    //? if >=1.21 {
    @Inject(method = "tick", at = @At("TAIL"))
    private void resowolution$onTickEnd(CallbackInfo ci) {
        IrisCompat.INSTANCE.onClientTickEnd();
    }
    //?}

    //? if >=1.21.11 {
    @Inject(method = "close", at = @At("HEAD"))
    private void resowolution$destroyUpscalers(CallbackInfo ci) {
        TemporalUpscaler.shutdown();
    }
    //?}
}
