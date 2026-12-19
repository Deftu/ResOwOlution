package dev.deftu.resowolution.mixin.legacy;

//? if <1.21 {
/*import dev.deftu.resowolution.render.OpaqueDepth;
import dev.deftu.resowolution.render.WorldScaler;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class OpaqueDepthLegacyMixin {
    @Inject(method = "render(IFJ)V", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V", args = "ldc=destroyProgress"))
    private void resowolution$captureOpaqueDepth(CallbackInfo ci) {
        if (OpaqueDepth.isPending() && WorldScaler.isSwapped()) {
            OpaqueDepth.capture();
        }
    }
}
*///?}
