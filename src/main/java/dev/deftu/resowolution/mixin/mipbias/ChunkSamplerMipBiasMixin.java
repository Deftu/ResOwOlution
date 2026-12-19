package dev.deftu.resowolution.mixin.mipbias;

//? if >=1.21.11 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.deftu.resowolution.render.MipBias;
import net.minecraft.client.renderer.LevelRenderer;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.OptionalDouble;

//? if >=26.3 {
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
//?} else {
/*import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
*///?}

@Mixin(LevelRenderer.class)
public class ChunkSamplerMipBiasMixin {
    @Shadow
    @Nullable
    private GpuSampler chunkLayerSampler;

    //? if >=26.1 {
    @Inject(method = "lambda$addMainPass$0", at = @At("HEAD"))
    //?} else {
    /*@Inject(method = "method_62214", at = @At("HEAD"))
    *///?}
    private void resowolution$dropStaleChunkSampler(CallbackInfo ci) {
        if (MipBias.chunkSamplerStale() && chunkLayerSampler != null) {
            chunkLayerSampler.close();
            chunkLayerSampler = null;
        }
    }

    //? if >=26.3 {
    @WrapOperation(method = "lambda$addMainPass$0", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/device/GpuDevice;createSampler(Lcom/mojang/renderpearl/api/textures/AddressMode;Lcom/mojang/renderpearl/api/textures/AddressMode;Lcom/mojang/renderpearl/api/textures/FilterMode;Lcom/mojang/renderpearl/api/textures/FilterMode;ILjava/util/OptionalDouble;)Lcom/mojang/renderpearl/api/textures/GpuSampler;"))
    //?} else if >=26.1 {
    /*@WrapOperation(method = "lambda$addMainPass$0", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/GpuDevice;createSampler(Lcom/mojang/blaze3d/textures/AddressMode;Lcom/mojang/blaze3d/textures/AddressMode;Lcom/mojang/blaze3d/textures/FilterMode;Lcom/mojang/blaze3d/textures/FilterMode;ILjava/util/OptionalDouble;)Lcom/mojang/blaze3d/textures/GpuSampler;"))
    *///?} else {
    /*@WrapOperation(method = "method_62214", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/GpuDevice;createSampler(Lcom/mojang/blaze3d/textures/AddressMode;Lcom/mojang/blaze3d/textures/AddressMode;Lcom/mojang/blaze3d/textures/FilterMode;Lcom/mojang/blaze3d/textures/FilterMode;ILjava/util/OptionalDouble;)Lcom/mojang/blaze3d/textures/GpuSampler;"))
    *///?}
    private GpuSampler resowolution$biasChunkSampler(
            GpuDevice device,
            AddressMode addressModeU,
            AddressMode addressModeV,
            FilterMode minFilter,
            FilterMode magFilter,
            int maxAnisotropy,
            OptionalDouble maxLod,
            Operation<GpuSampler> original
    ) {
        MipBias.beginChunkSampler();
        GpuSampler sampler;
        try {
            sampler = original.call(device, addressModeU, addressModeV, minFilter, magFilter, maxAnisotropy, maxLod);
        } finally {
            MipBias.pendingSamplerBias = 0f;
        }

        MipBias.finishChunkSampler(sampler);
        return sampler;
    }
}
//?}
