package dev.deftu.resowolution.mixin.legacy;

import org.spongepowered.asm.mixin.Mixin;

//? if >=1.21 {
import net.minecraft.client.renderer.LevelRenderer;
//?} else {
/*import dev.deftu.resowolution.render.EntityMotion;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.render.Culler;
import net.minecraft.client.render.world.WorldRenderer;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

//? if >=1.21 {
@Mixin(LevelRenderer.class)
//?} else {
/*@Mixin(WorldRenderer.class)
*///?}
public class EntityMotionLegacyMixin {
    //? if <1.21 {
    /*@Inject(method = "renderEntities", at = @At("HEAD"))
    private void resowolution$beginEntityCapture(Entity camera, Culler culler, float tickDelta, CallbackInfo ci) {
        EntityMotion.beginCapture(camera, tickDelta);
    }

    @Inject(method = "renderEntities", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V", args = "ldc=entities"))
    private void resowolution$capturePreEntityDepth(Entity camera, Culler culler, float tickDelta, CallbackInfo ci) {
        EntityMotion.capturePreEntityDepth();
    }

    // The slice skips the global-entity and outline loops, which call the same method earlier.
    @ModifyArg(
        method = "renderEntities",
        slice = @Slice(from = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V", args = "ldc=entities")),
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/entity/EntityRenderDispatcher;render(Lnet/minecraft/entity/Entity;F)Z"),
        index = 0
    )
    private Entity resowolution$recordEntity(Entity entity, float tickDelta) {
        EntityMotion.record(entity, tickDelta);
        return entity;
    }

    @ModifyArg(
        method = "renderEntities",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/block/entity/BlockEntityRenderDispatcher;render(Lnet/minecraft/block/entity/BlockEntity;FI)V"),
        index = 0
    )
    private BlockEntity resowolution$recordBlockEntity(BlockEntity blockEntity, float tickDelta, int blockMiningProgress) {
        EntityMotion.recordBlockEntity(blockEntity, tickDelta);
        return blockEntity;
    }
    *///?}
}
