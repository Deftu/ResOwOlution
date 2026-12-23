package dev.deftu.resowolution.mixin.legacy.argentum;

//? if <1.21 {
/*import dev.deftu.resowolution.render.EntityMotion;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// Argentum draws entities from its own loops, which vanilla's LevelRenderer hooks never see.
@Pseudo
@Mixin(targets = "dev.rdh.argentum.impl.render.terrain.ArgentumWorldRenderer", remap = false)
public class ArgentumWorldRendererMixin {
    @ModifyArg(
        method = "renderEntities",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/entity/EntityRenderDispatcher;render(Lnet/minecraft/world/entity/Entity;F)Z", remap = true),
        index = 0,
        remap = false
    )
    private Entity resowolution$recordEntity(Entity entity, float tickDelta) {
        EntityMotion.record(entity, tickDelta);
        return entity;
    }

    @ModifyArg(
        method = "renderBlockEntityList",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/block/entity/BlockEntityRenderDispatcher;render(Lnet/minecraft/world/level/block/entity/BlockEntity;FI)V", remap = true),
        index = 0,
        remap = false
    )
    private BlockEntity resowolution$recordBlockEntity(BlockEntity blockEntity, float tickDelta, int blockMiningProgress) {
        EntityMotion.recordBlockEntity(blockEntity, tickDelta);
        return blockEntity;
    }
}
*///?}
