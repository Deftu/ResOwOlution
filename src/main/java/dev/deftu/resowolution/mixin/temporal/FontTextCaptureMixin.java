package dev.deftu.resowolution.mixin.temporal;

//? if >=1.21 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.deftu.resowolution.render.EntityMotion;
import net.minecraft.client.gui.Font;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

//? if >=1.21.11 && <26.2 {
/*import org.spongepowered.asm.mixin.injection.ModifyVariable;
*///?}
   //? if >=26.1 && <26.2 {
   /*import org.joml.Matrix4fc;
   *///?} else if >=1.21 && <26.1 {
   /*import org.joml.Matrix4f;
   *///?}
   //? if >=1.21 && <1.21.11 {
   /*import net.minecraft.util.FormattedCharSequence;
   import org.spongepowered.asm.mixin.Unique;
   *///?}
//? if >=26.3 {
import net.minecraft.client.gui.font.TextRenderable;
//?}

@Mixin(Font.class)
public class FontTextCaptureMixin {
    //? if >=1.21.11 {
    @ModifyReturnValue(
            method = {
                    "prepareText(Ljava/lang/String;FFIZI)Lnet/minecraft/client/gui/Font$PreparedText;",
                    "prepareText(Lnet/minecraft/util/FormattedCharSequence;FFIZZI)Lnet/minecraft/client/gui/Font$PreparedText;"
            },
            at = @At("RETURN")
    )
    private Font.PreparedText resowolution$captureTextBounds(Font.PreparedText text) {
        if (EntityMotion.getHasPendingTextPose() && text instanceof Font.PreparedTextBuilder bounds) {
            EntityMotion.captureTextBounds(
                    bounds.left,
                    bounds.top,
                    bounds.right,
                    bounds.bottom
            );
        }

        return text;
    }
    //?} else {
    /*@ModifyReturnValue(
        method = "renderText(Ljava/lang/String;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)F",
        at = @At("RETURN")
    )
    private float resowolution$captureString(
        float end,
        String text,
        float x,
        float y,
        int color,
        boolean dropShadow,
        Matrix4f pose
    ) {
        resowolution$captureLine(end, x, y, pose);
        return end;
    }

    @ModifyReturnValue(
        method = "renderText(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)F",
        at = @At("RETURN")
    )
    private float resowolution$captureSequence(
        float end,
        FormattedCharSequence text,
        float x,
        float y,
        int color,
        boolean dropShadow,
        Matrix4f pose
    ) {
        resowolution$captureLine(end, x, y, pose);
        return end;
    }

    // Matches the background box StringRenderOutput.finish draws.
    @Unique
    private static void resowolution$captureLine(float end, float x, float y, Matrix4f pose) {
        if (EntityMotion.isCapturingText()) EntityMotion.captureText(pose, x - 1f, y - 1f, end + 1f, y + 9f);
    }
    *///?}

    //? if >=1.21.11 && <26.2 {
    /*@ModifyVariable(
        method = {
            //? if >=26.1 {
            "drawInBatch(Ljava/lang/String;FFIZLorg/joml/Matrix4fc;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V",
            "drawInBatch(Lnet/minecraft/network/chat/Component;FFIZLorg/joml/Matrix4fc;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V",
            "drawInBatch(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4fc;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V"
            //?} else {
            /^"drawInBatch(Ljava/lang/String;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V",
            "drawInBatch(Lnet/minecraft/network/chat/Component;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V",
            "drawInBatch(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V"
            ^///?}
        },
        at = @At("HEAD"),
        argsOnly = true
    )
    //? if >=26.1 {
    private Matrix4fc resowolution$offerTextPose(Matrix4fc pose) {
    //?} else {
    /^private Matrix4f resowolution$offerTextPose(Matrix4f pose) {
    ^///?}
        EntityMotion.offerTextPose(pose);
        return pose;
    }
    *///?}

    //? if >=26.3 {
    @ModifyReturnValue(method = "prepareBackground", at = @At("RETURN"))
    private TextRenderable resowolution$captureBackground(
            TextRenderable background,
            float x0,
            float y0,
            float x1,
            float y1
    ) {
        if (EntityMotion.getHasPendingTextPose()) {
            EntityMotion.captureTextBounds(Math.min(x0, x1), Math.min(y0, y1), Math.max(x0, x1), Math.max(y0, y1));
        }

        return background;
    }
    //?}
}
//?}
