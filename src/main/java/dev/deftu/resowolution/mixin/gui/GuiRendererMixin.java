package dev.deftu.resowolution.mixin.gui;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;

//? if >=1.21.11 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.Window;
import dev.deftu.resowolution.gui.PreciseGuiScale;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
//?}

//? if >=1.21.11 {
@Mixin(GuiRenderer.class)
//?} else {
/*@Mixin(Minecraft.class)
*///?}
public class GuiRendererMixin {
    //? if >=1.21.11 {
    //? if >=26.4 {
    /*@Unique
    private static final String resowolution$SCISSOR_METHOD = "tryEnableScissor";
    *///?} else {
    @Unique
    private static final String resowolution$SCISSOR_METHOD = "enableScissor";
    //?}

    //? if >=26.3 {
    @Unique
    private static final String resowolution$SCISSOR_CALL = "Lcom/mojang/renderpearl/api/commands/RenderPass;enableScissor(IIII)V";
    //?} else {
    /*@Unique
    private static final String resowolution$SCISSOR_CALL = "Lcom/mojang/blaze3d/systems/RenderPass;enableScissor(IIII)V";
    *///?}

    //? if >=26.1 {
    @ModifyArg(method = "draw", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Projection;setupOrtho(FFFFZ)V"), index = 2)
    //?} else {
    /*@ModifyArg(method = "draw", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/CachedOrthoProjectionMatrixBuffer;getBuffer(FF)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;"), index = 0)
    *///?}
    private float resowolution$preciseWidth(float width) {
        return PreciseGuiScale.getApplied() ? resowolution$window().getWidth() / PreciseGuiScale.getScale() : width;
    }

    //? if >=26.1 {
    @ModifyArg(method = "draw", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Projection;setupOrtho(FFFFZ)V"), index = 3)
    //?} else {
    /*@ModifyArg(method = "draw", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/CachedOrthoProjectionMatrixBuffer;getBuffer(FF)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;"), index = 1)
    *///?}
    private float resowolution$preciseHeight(float height) {
        return PreciseGuiScale.getApplied() ? resowolution$window().getHeight() / PreciseGuiScale.getScale() : height;
    }

    @ModifyArg(method = resowolution$SCISSOR_METHOD, at = @At(value = "INVOKE", target = resowolution$SCISSOR_CALL), index = 0)
    private int resowolution$preciseScissorX(int x, @Local(argsOnly = true) ScreenRectangle rectangle) {
        if (!PreciseGuiScale.getApplied()) {
            return x;
        }

        return resowolution$scaled(rectangle.left(), 0, resowolution$window().getWidth());
    }

    @ModifyArg(method = resowolution$SCISSOR_METHOD, at = @At(value = "INVOKE", target = resowolution$SCISSOR_CALL), index = 1)
    private int resowolution$preciseScissorY(int y, @Local(argsOnly = true) ScreenRectangle rectangle) {
        if (!PreciseGuiScale.getApplied()) {
            return y;
        }

        int windowHeight = resowolution$window().getHeight();
        int top = resowolution$scaled(rectangle.top(), 0, windowHeight);
        return windowHeight - resowolution$scaled(rectangle.bottom(), top, windowHeight);
    }

    // Math.max ordinals 0 and 1 are the scissor width and height.
    @ModifyExpressionValue(method = resowolution$SCISSOR_METHOD, at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(II)I", ordinal = 0))
    private int resowolution$preciseScissorWidth(int width, @Local(argsOnly = true) ScreenRectangle rectangle) {
        if (!PreciseGuiScale.getApplied()) {
            return width;
        }

        int windowWidth = resowolution$window().getWidth();
        int left = resowolution$scaled(rectangle.left(), 0, windowWidth);
        return resowolution$scaled(rectangle.right(), left, windowWidth) - left;
    }

    @ModifyExpressionValue(method = resowolution$SCISSOR_METHOD, at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(II)I", ordinal = 1))
    private int resowolution$preciseScissorHeight(int height, @Local(argsOnly = true) ScreenRectangle rectangle) {
        if (!PreciseGuiScale.getApplied()) {
            return height;
        }

        int windowHeight = resowolution$window().getHeight();
        int top = resowolution$scaled(rectangle.top(), 0, windowHeight);
        return resowolution$scaled(rectangle.bottom(), top, windowHeight) - top;
    }

    @Unique
    private static int resowolution$scaled(int coordinate, int min, int max) {
        double scale = PreciseGuiScale.getScale();
        return Math.clamp((long) (coordinate * scale), min, max);
    }

    @Unique
    private static Window resowolution$window() {
        return Minecraft.getInstance().getWindow();
    }
    //?}
}
