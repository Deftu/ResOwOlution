package dev.deftu.resowolution.mixin.polydium;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

//? if >=1.21.11 && <26.2 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.deftu.resowolution.temporal.VulkanUpscalerPatch;
import java.util.Set;
import org.polyfrost.polydium.vulkan.VulkanDebug;
import org.spongepowered.asm.mixin.injection.At;
*///?}

@Pseudo
@Mixin(targets = "org.polyfrost.polydium.vulkan.VulkanInstance", remap = false)
public class PolydiumVulkanInstanceMixin {
    //? if >=1.21.11 && <26.2 {
    /*@WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lorg/polyfrost/polydium/vulkan/VulkanDebug;create(IZLjava/util/Set;Ljava/util/Set;)Lorg/polyfrost/polydium/vulkan/VulkanDebug;"), remap = false)
    private VulkanDebug resowolution$enableUpscalerExtensions(int verbosity, boolean wantsDebugLabels, Set<String> availableExtensions, Set<String> enabledExtensions, Operation<VulkanDebug> original) {
        VulkanUpscalerPatch.enableInstanceExtensions(availableExtensions, enabledExtensions);
        return original.call(verbosity, wantsDebugLabels, availableExtensions, enabledExtensions);
    }
    *///?}
}
