package dev.deftu.resowolution.mixin.legacy;

import org.spongepowered.asm.mixin.Mixin;

//? if <1.21 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.deftu.resowolution.render.EntityMotion;
import net.minecraft.client.render.TextRenderer;
import org.spongepowered.asm.mixin.injection.At;
*///?} else {
import net.minecraft.client.Minecraft;
//?}

//? if <1.21 {
/*@Mixin(TextRenderer.class)
*///?} else {
@Mixin(Minecraft.class)
//?}
public class TextRendererCaptureMixin {
    //? if <1.21 {
    /*@ModifyReturnValue(method = "drawLayer(Ljava/lang/String;FFIZ)I", at = @At("RETURN"))
    private int resowolution$captureText(int end, @Local(argsOnly = true, ordinal = 0) float x, @Local(argsOnly = true, ordinal = 1) float y) {
        // Matches the background box EntityRenderer.renderNameTag draws.
        if (EntityMotion.isCapturingText()) EntityMotion.captureText(x - 1f, y - 1f, end + 1f, y + 8f);
        return end;
    }
    *///?}
}
