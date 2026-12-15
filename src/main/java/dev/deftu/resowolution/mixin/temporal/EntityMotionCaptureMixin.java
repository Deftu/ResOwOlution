package dev.deftu.resowolution.mixin.temporal;

import org.spongepowered.asm.mixin.Mixin;

//? if >=26.2 {
import net.minecraft.client.renderer.extract.LevelExtractor;
//?} else if >=1.21 {
/*import net.minecraft.client.renderer.LevelRenderer;
*///?} else {
/*import net.minecraft.client.render.world.WorldRenderer;
*///?}

//? if >=1.21 {
import dev.deftu.resowolution.render.EntityMotion;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

//? if >=1.21 && <1.21.11 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
*///?} else if >=1.21.11 {
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
//?}

//? if >=26.2 {
@Mixin(LevelExtractor.class)
//?} else if >=1.21 {
/*@Mixin(LevelRenderer.class)
*///?} else {
/*@Mixin(WorldRenderer.class)
*///?}
public class EntityMotionCaptureMixin {
    //? if >=1.21.11 {
    @Inject(method = "extractVisibleEntities", at = @At("HEAD"))
    //?} else if >=1.21 {
    /*@Inject(method = "renderLevel", at = @At("HEAD"))
    *///?}
    //? if >=1.21 {
    private void resowolution$beginEntityCapture(CallbackInfo ci) {
        EntityMotion.beginCapture();
    }
    //?}

    //? if >=26.2 {
    @ModifyArg(method = "extractVisibleEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/extract/LevelExtractor;extractEntity(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;"), index = 0)
    //?} else if >=1.21.11 {
    /*@ModifyArg(method = "extractVisibleEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;extractEntity(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;"), index = 0)
    *///?} else if >=1.21 {
    /*@ModifyArg(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;renderEntity(Lnet/minecraft/world/entity/Entity;DDDFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;)V"), index = 0)
    *///?}
    //? if >=1.21.11 {
    private Entity resowolution$recordEntity(Entity entity, float partialTick) {
    //?} else if >=1.21 {
    /*private Entity resowolution$recordEntity(Entity entity, double cameraX, double cameraY, double cameraZ, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource) {
    *///?}
    //? if >=1.21 {
        EntityMotion.record(entity, partialTick);
        return entity;
    }
    //?}

    //? if >=26.2 {
    @ModifyArg(method = "extractVisibleBlockEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderDispatcher;tryExtractRenderState(Lnet/minecraft/world/level/block/entity/BlockEntity;FLnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;Z)Lnet/minecraft/client/renderer/blockentity/state/BlockEntityRenderState;"), index = 0)
    private BlockEntity resowolution$recordBlockEntity(BlockEntity blockEntity, float partialTick, ModelFeatureRenderer.CrumblingOverlay breakProgress, boolean globallyRendered) {
    //?} else if >=1.21.11 {
    /*@ModifyArg(method = "extractVisibleBlockEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderDispatcher;tryExtractRenderState(Lnet/minecraft/world/level/block/entity/BlockEntity;FLnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)Lnet/minecraft/client/renderer/blockentity/state/BlockEntityRenderState;"), index = 0)
    private BlockEntity resowolution$recordBlockEntity(BlockEntity blockEntity, float partialTick, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
    *///?} else if >=1.21 {
    /*@ModifyArg(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderDispatcher;render(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;)V"), index = 0)
    private BlockEntity resowolution$recordBlockEntity(BlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource) {
    *///?}
    //? if >=1.21 {
        EntityMotion.recordBlockEntity(blockEntity, partialTick);
        return blockEntity;
    }
    //?}
}
