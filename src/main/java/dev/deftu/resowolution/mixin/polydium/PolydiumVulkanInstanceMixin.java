package dev.deftu.resowolution.mixin.polydium;

//? if >=1.21.11 && <26.2 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.deftu.resowolution.temporal.VulkanUpscalerPatch;
import org.polyfrost.polydium.vulkan.VulkanDebug;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import java.util.Set;

@Pseudo
@Mixin(targets = "org.polyfrost.polydium.vulkan.VulkanInstance", remap = false)
public class PolydiumVulkanInstanceMixin {
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lorg/polyfrost/polydium/vulkan/VulkanDebug;create(IZLjava/util/Set;Ljava/util/Set;)Lorg/polyfrost/polydium/vulkan/VulkanDebug;"), remap = false)
    private VulkanDebug resowolution$enableUpscalerExtensions(int verbosity, boolean wantsDebugLabels, Set<String> availableExtensions, Set<String> enabledExtensions, Operation<VulkanDebug> original) {
        VulkanUpscalerPatch.enableInstanceExtensions(availableExtensions, enabledExtensions);
        return original.call(verbosity, wantsDebugLabels, availableExtensions, enabledExtensions);
    }
}
*///?}
