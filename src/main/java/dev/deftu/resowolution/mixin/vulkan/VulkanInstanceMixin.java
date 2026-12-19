package dev.deftu.resowolution.mixin.vulkan;

//? if >=26.2 {
import com.llamalad7.mixinextras.sugar.Local;
import dev.deftu.resowolution.temporal.VulkanUpscalerPatch;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.Set;

//? if >=26.3 {
import com.mojang.renderpearl.backend.vulkan.VulkanInstance;
//?} else {
/*import com.mojang.blaze3d.vulkan.VulkanInstance;
*///?}

@Mixin(VulkanInstance.class)
public class VulkanInstanceMixin {
    @Shadow
    @Final
    private Set<String> enabledExtensions;

    //? if >=26.3 {
    @Inject(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanDebug;create"))
    //?} else {
    /*@Inject(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vulkan/VulkanDebug;create(IZLjava/util/Set;Ljava/util/Set;)Lcom/mojang/blaze3d/vulkan/VulkanDebug;"))
    *///?}
    private void resowolution$enableUpscalerExtensions(CallbackInfo ci, @Local(name = "availableExtensions") Set<String> availableExtensions) {
        VulkanUpscalerPatch.enableInstanceExtensions(availableExtensions, enabledExtensions);
    }
}
//?}
