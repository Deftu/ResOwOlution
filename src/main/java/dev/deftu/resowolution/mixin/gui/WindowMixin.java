package dev.deftu.resowolution.mixin.gui;

import org.spongepowered.asm.mixin.Mixin;

//? if >=1.21 {
import com.mojang.blaze3d.platform.Window;
//?} else {
/*import net.minecraft.client.render.Window;
*///?}

//? if >=1.21.11 || <1.21 {
import dev.deftu.resowolution.gui.PreciseGuiScale;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

//? if <1.21 {
/*import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mutable;
*///?}

@Mixin(Window.class)
public class WindowMixin {
    //? if >=1.21.11 {
    @Shadow
    private int guiScaledWidth;

    @Shadow
    private int guiScaledHeight;

    @Shadow
    private int framebufferWidth;

    @Shadow
    private int framebufferHeight;

    @Shadow
    private int guiScale;

    // Mods (Better Screens) swap the scale mid-frame and restore it with the option's scale. Any other
    // scale is theirs and must be left alone, or their layout and mouse mapping break.
    @Inject(method = "setGuiScale", at = @At("TAIL"))
    private void resowolution$preciseScale(CallbackInfo ci) {
        if (!PreciseGuiScale.getActive()) {
            PreciseGuiScale.setApplied(false);
            return;
        }

        int ownScale = PreciseGuiScale.getVanillaScale();
        if (guiScale != ownScale && guiScale != resowolution$optionScale()) {
            PreciseGuiScale.setApplied(false);
            return;
        }

        guiScale = ownScale;
        resowolution$applyPreciseScale(framebufferWidth, framebufferHeight);
        PreciseGuiScale.setApplied(true);
    }

    @Unique
    private int resowolution$optionScale() {
        Minecraft minecraft = Minecraft.getInstance();
        return ((Window) (Object) this).calculateScale(minecraft.options.guiScale().get(), minecraft.isEnforceUnicode());
    }
    //?} else if <1.21 {
    /*@Shadow
    @Final
    @Mutable
    private double scaledWidth;

    @Shadow
    @Final
    @Mutable
    private double scaledHeight;

    @Shadow
    private int width;

    @Shadow
    private int height;

    @Shadow
    private int scale;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void resowolution$preciseScale(Minecraft minecraft, CallbackInfo ci) {
        resowolution$applyPreciseScale(minecraft.width, minecraft.height);
    }
    *///?}

    //? if >=1.21.11 || <1.21 {
    @Unique
    private void resowolution$applyPreciseScale(int windowWidth, int windowHeight) {
        //? if <1.21 {
        /*if (!PreciseGuiScale.getActive()) return;
        *///?}
        int guiWidth = PreciseGuiScale.scaledSize(windowWidth);
        int guiHeight = PreciseGuiScale.scaledSize(windowHeight);
        //? if >=1.21.11 {
        guiScaledWidth = guiWidth;
        guiScaledHeight = guiHeight;
        //?} else {
        /*float precise = PreciseGuiScale.getScale();
        scale = PreciseGuiScale.getVanillaScale();
        scaledWidth = windowWidth / (double) precise;
        scaledHeight = windowHeight / (double) precise;
        width = guiWidth;
        height = guiHeight;
        *///?}
    }
    //?}
}
