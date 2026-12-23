package dev.deftu.resowolution.mixin.legacy;

//? if <1.21 {
/*import dev.deftu.resowolution.render.EntityMotion;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Argentum draws entities from the same injection point as the pre-entity depth copy, which has to run first.
@Mixin(value = LevelRenderer.class, priority = 900)
public class EntityMotionLegacyMixin {
    @Inject(method = "renderEntities", at = @At("HEAD"))
    private void resowolution$beginEntityCapture(Entity camera, Frustum culler, float tickDelta, CallbackInfo ci) {
        EntityMotion.beginCapture(camera, tickDelta);
    }

    @Inject(method = "renderEntities", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V", args = "ldc=entities"))
    private void resowolution$capturePreEntityDepth(Entity camera, Frustum culler, float tickDelta, CallbackInfo ci) {
        EntityMotion.capturePreEntityDepth();
    }

    // The slice skips the global-entity and outline loops, which call the same method earlier.
    @ModifyArg(
        method = "renderEntities",
        slice = @Slice(from = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V", args = "ldc=entities")),
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/entity/EntityRenderDispatcher;render(Lnet/minecraft/world/entity/Entity;F)Z"),
        index = 0
    )
    private Entity resowolution$recordEntity(Entity entity, float tickDelta) {
        EntityMotion.record(entity, tickDelta);
        return entity;
    }

    @ModifyArg(
        method = "renderEntities",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/block/entity/BlockEntityRenderDispatcher;render(Lnet/minecraft/world/level/block/entity/BlockEntity;FI)V"),
        index = 0
    )
    private BlockEntity resowolution$recordBlockEntity(BlockEntity blockEntity, float tickDelta, int blockMiningProgress) {
        EntityMotion.recordBlockEntity(blockEntity, tickDelta);
        return blockEntity;
    }
}
*///?}
