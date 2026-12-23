package dev.deftu.resowolution.mixin.legacy;

//? if <1.21 {
/*import dev.deftu.resowolution.render.WorldScaler;
import dev.deftu.resowolution.temporal.TemporalUpscaler;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftFrameStartMixin {
    @Inject(method = "runGame", at = @At("HEAD"))
    private void resowolution$beforeFrame(CallbackInfo ci) {
        WorldScaler.beforeFrame();
    }

    @Inject(method = "shutdown", at = @At("HEAD"))
    private void resowolution$destroyUpscalers(CallbackInfo ci) {
        TemporalUpscaler.shutdown();
    }
}
*///?}
