package dev.deftu.resowolution.mixin.temporal;

//? if >=26.2 {
import org.spongepowered.asm.mixin.Mixin;

//? if >=26.3 {
import dev.deftu.resowolution.render.EntityMotion;
import net.minecraft.client.renderer.feature.TextFeatureRenderer;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
//?} else {
/*import dev.deftu.resowolution.render.EntityMotion;
import net.minecraft.client.renderer.feature.NameTagFeatureRenderer;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
*///?}

//? if >=26.3 {
@Mixin(TextFeatureRenderer.class)
//?} else {
/*@Mixin(NameTagFeatureRenderer.class)
*///?}
public class TextFeaturePoseMixin {
    //? if >=26.3 {
    @ModifyArg(method = "buildGroup", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4f;set(Lorg/joml/Matrix4fc;)Lorg/joml/Matrix4f;"))
    private Matrix4fc resowolution$offerTextPose(Matrix4fc pose) {
        EntityMotion.offerTextPose(pose);
        return pose;
    }
    //?} else {
    /*@ModifyVariable(method = "prepareText", at = @At("HEAD"), argsOnly = true)
    private static NameTagFeatureRenderer.Submit resowolution$offerTextPose(NameTagFeatureRenderer.Submit nameTag) {
        EntityMotion.offerTextPose(nameTag.pose());
        return nameTag;
    }
    *///?}
}
//?}
