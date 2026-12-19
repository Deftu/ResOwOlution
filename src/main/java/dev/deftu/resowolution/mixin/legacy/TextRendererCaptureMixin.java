package dev.deftu.resowolution.mixin.legacy;

//? if <1.21 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.deftu.resowolution.render.EntityMotion;
import net.minecraft.client.gui.Font;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Font.class)
public class TextRendererCaptureMixin {
    @ModifyReturnValue(method = "drawLayer(Ljava/lang/String;FFIZ)I", at = @At("RETURN"))
    private int resowolution$captureText(int end, String text, float x, float y) {
        // Matches the background box EntityRenderer.renderNameTag draws.
        if (EntityMotion.isCapturingText()) EntityMotion.captureText(x - 1f, y - 1f, end + 1f, y + 8f);
        return end;
    }
}
*///?}
