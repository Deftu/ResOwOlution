package dev.deftu.resowolution.mixin.temporal;

import org.spongepowered.asm.mixin.Mixin;

//? if >=1.21.11 {
import dev.deftu.resowolution.render.EntityMotion;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SingleQuadParticle;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
//?} else {
/*import net.minecraft.client.Minecraft;
*///?}

//? if >=26.1 {
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
//?} else if >=1.21.11 {
/*import net.minecraft.client.renderer.state.QuadParticleRenderState;
*///?}

//? if >=1.21.11 {
@Mixin(SingleQuadParticle.class)
public abstract class ParticleMotionCaptureMixin extends Particle {
//?} else {
/*@Mixin(Minecraft.class)
public abstract class ParticleMotionCaptureMixin {
*///?}
//? if >=1.21.11 {
    protected ParticleMotionCaptureMixin(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
    }

    @Shadow
    protected abstract SingleQuadParticle.Layer getLayer();

    @Shadow
    public abstract float getQuadSize(float partialTick);

    // Translucent particles draw after the opaque depth capture, so the reactive mask already covers them.
    //? if >=26.1 {
    @ModifyArg(method = "extract", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/SingleQuadParticle;extractRotatedQuad(Lnet/minecraft/client/renderer/state/level/QuadParticleRenderState;Lnet/minecraft/client/Camera;Lorg/joml/Quaternionf;F)V"), index = 2)
    //?} else {
    /*@ModifyArg(method = "extract", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/SingleQuadParticle;extractRotatedQuad(Lnet/minecraft/client/renderer/state/QuadParticleRenderState;Lnet/minecraft/client/Camera;Lorg/joml/Quaternionf;F)V"), index = 2)
    *///?}
    private Quaternionf resowolution$recordParticle(QuadParticleRenderState state, Camera camera, Quaternionf rotation, float partialTick) {
        if (EntityMotion.isTrackingParticles() && !getLayer().translucent()) {
            EntityMotion.recordParticle(xo, yo, zo, x, y, z, partialTick, getQuadSize(partialTick));
        }

        return rotation;
    }
//?}
}
