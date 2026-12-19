package dev.deftu.resowolution.mixin.gui;

import com.llamalad7.mixinextras.sugar.Local;
import dev.deftu.resowolution.gui.CompareOverlay;
import dev.deftu.resowolution.render.CompareView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >=26.2 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
//?} else if >=26.1 {
/*import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else if >=1.21 {
/*import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
*///?} else {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.render.Window;
*///?}

//? if >=26.2 {
@Mixin(Hud.class)
//?} else if >=1.21 {
/*@Mixin(Gui.class)
*///?} else {
/*@Mixin(Gui.class)
*///?}
public class CompareHudMixin {
    //? if >=26.4 {
    /*@Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("TAIL"))
    *///?} else if >=26.1 {
    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V", at = @At("TAIL"))
    //?} else if >=1.21 {
    /*@Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V", at = @At("TAIL"))
    *///?} else {
    /*@Inject(method = "render(F)V", at = @At("TAIL"))
    *///?}
    private void resowolution$drawCompareLabels(
            CallbackInfo ci
            //? if >=26.1 {
            , @Local(argsOnly = true) GuiGraphicsExtractor graphics
            //?} else if >=1.21 {
            /*, @Local(argsOnly = true) GuiGraphics graphics
            *///?}
    ) {
        if (!CompareView.getOverlayVisible()) return;
        //? if >=1.21 {
        CompareOverlay.drawHud(graphics, graphics.guiWidth(), graphics.guiHeight());
        //?} else {
        /*// render(F) has no Window local at TAIL; this only allocates while the compare view is open.
        Window window = new Window(Minecraft.getInstance());
        CompareOverlay.drawHud(Minecraft.getInstance().font, window.getWidth(), window.getHeight());
        *///?}
    }
}
