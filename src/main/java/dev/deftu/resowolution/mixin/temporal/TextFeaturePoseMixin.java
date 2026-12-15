package dev.deftu.resowolution.mixin.temporal;

import org.spongepowered.asm.mixin.Mixin;

//? if >=26.3 {
import dev.deftu.resowolution.render.EntityMotion;
import net.minecraft.client.renderer.feature.TextFeatureRenderer;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
//?} else if >=26.2 {
/*import dev.deftu.resowolution.render.EntityMotion;
import net.minecraft.client.renderer.feature.NameTagFeatureRenderer;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
*///?} else {
/*import net.minecraft.client.Minecraft;
*///?}

//? if >=26.3 {
@Mixin(TextFeatureRenderer.class)
//?} else if >=26.2 {
/*@Mixin(NameTagFeatureRenderer.class)
*///?} else {
/*@Mixin(Minecraft.class)
*///?}
public class TextFeaturePoseMixin {
    //? if >=26.3 {
    @ModifyArg(method = "buildGroup", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4f;set(Lorg/joml/Matrix4fc;)Lorg/joml/Matrix4f;"))
    private Matrix4fc resowolution$offerTextPose(Matrix4fc pose) {
        EntityMotion.offerTextPose(pose);
        return pose;
    }
    //?} else if >=26.2 {
    /*@ModifyVariable(method = "prepareText", at = @At("HEAD"), argsOnly = true)
    private static NameTagFeatureRenderer.Submit resowolution$offerTextPose(NameTagFeatureRenderer.Submit nameTag) {
        EntityMotion.offerTextPose(nameTag.pose());
        return nameTag;
    }
    *///?}
}
