package dev.deftu.resowolution.mixin.temporal;

import org.spongepowered.asm.mixin.Mixin;

//? if >=1.21 {
import net.minecraft.client.renderer.GameRenderer;
//?} else {
/*import net.minecraft.client.render.GameRenderer;
*///?}

//? if >=1.21 {
import com.llamalad7.mixinextras.sugar.Local;
import dev.deftu.resowolution.temporal.TemporalFrame;
import net.minecraft.client.Camera;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

//? if >=1.21 {
import net.minecraft.world.phys.Vec3;
//?}

//? if >=1.21.11 {
import dev.deftu.resowolution.render.OutlineProjection;
//?}

//? if >=26.1 {
import net.minecraft.client.renderer.state.level.CameraRenderState;
//?} else if >=1.21 {
/*import org.joml.Quaternionf;
*///?}

@Mixin(GameRenderer.class)
public class GameRendererJitterMixin {
    //? if >=1.21 {
    @Unique
    private static final float[] resowolution$projection = new float[16];

    @Unique
    private static final float[] resowolution$viewRotation = new float[16];

    @Unique
    private static final float[] resowolution$jittered = new float[16];
    //?}

    //? if >=1.21 && <26.1 {
    /*@Unique
    private static final Matrix4f resowolution$viewRotationMatrix = new Matrix4f();

    @Unique
    private static final Quaternionf resowolution$inverseRotation = new Quaternionf();
    *///?}

    //? if >=1.21 {
    //? if >=26.3 {
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ProjectionMatrixBuffer;getBuffer(Lorg/joml/Matrix4f;)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;"))
    //?} else if >=26.1 {
    /*@Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ProjectionMatrixBuffer;getBuffer(Lorg/joml/Matrix4f;)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;"))
    *///?} else if >=1.21.11 {
    /*@Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/PerspectiveProjectionMatrixBuffer;getBuffer(Lorg/joml/Matrix4f;)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;"))
    *///?} else {
    /*@Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;resetProjectionMatrix(Lorg/joml/Matrix4f;)V"))
    *///?}
    //? if >=26.1 {
    private void resowolution$jitterProjection(CallbackInfo ci, @Local(name = "projectionMatrix") Matrix4f projection, @Local(name = "cameraState") CameraRenderState cameraState) {
    //?} else {
    /*private void resowolution$jitterProjection(CallbackInfo ci, @Local(ordinal = 0) Matrix4f projection) {
    *///?}
        if (!TemporalFrame.INSTANCE.getJitterEnabled()) {
            return;
        }

        //? if >=26.1 {
        Vec3 position = cameraState.pos;
        cameraState.viewRotationMatrix.get(resowolution$viewRotation);
        float near = Camera.PROJECTION_Z_NEAR;
        float far = cameraState.depthFar;
        //?} else {
        /*GameRenderer renderer = (GameRenderer) (Object) this;
        Camera camera = renderer.getMainCamera();
        resowolution$viewRotationMatrix.rotation(camera.rotation().conjugate(resowolution$inverseRotation)).get(resowolution$viewRotation);
        float near = 0.05F;
        float far = renderer.getDepthFar();
        *///?}
        //? if >=1.21.11 && <26.1 {
        /*Vec3 position = camera.position();
        *///?} else if <1.21.11 {
        /*Vec3 position = camera.getPosition();
        *///?}
        projection.get(resowolution$projection);
        TemporalFrame.INSTANCE.record(resowolution$projection, resowolution$viewRotation, position.x, position.y, position.z, near, far);
        TemporalFrame.INSTANCE.applyJitter(resowolution$projection, resowolution$jittered);
        projection.set(resowolution$jittered);
        //? if >=1.21.11 {
        OutlineProjection.prepare(resowolution$projection);
        //?}
    }
    //?}
}
