package dev.deftu.resowolution.mixin.vulkan;

import org.spongepowered.asm.mixin.Mixin;

//? if >=26.2 {
import com.llamalad7.mixinextras.sugar.Local;
import dev.deftu.resowolution.temporal.VulkanUpscalerPatch;
import java.util.Set;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

//? if >=26.3 {
import com.mojang.renderpearl.backend.vulkan.VulkanInstance;
//?} else if >=26.2 {
/*import com.mojang.blaze3d.vulkan.VulkanInstance;
*///?} else {
/*import net.minecraft.client.Minecraft;
*///?}

//? if >=26.2 {
@Mixin(VulkanInstance.class)
//?} else {
/*@Mixin(Minecraft.class)
*///?}
public class VulkanInstanceMixin {
    //? if >=26.2 {
    @Shadow
    @Final
    private Set<String> enabledExtensions;

    //? if >=26.3 {
    @Inject(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanDebug;create(IZLjava/util/Set;Ljava/util/Set;)Lcom/mojang/renderpearl/backend/vulkan/VulkanDebug;"))
    //?} else {
    /*@Inject(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vulkan/VulkanDebug;create(IZLjava/util/Set;Ljava/util/Set;)Lcom/mojang/blaze3d/vulkan/VulkanDebug;"))
    *///?}
    private void resowolution$enableUpscalerExtensions(CallbackInfo ci, @Local(name = "availableExtensions") Set<String> availableExtensions) {
        VulkanUpscalerPatch.enableInstanceExtensions(availableExtensions, enabledExtensions);
    }
    //?}
}
