package dev.deftu.resowolution.mixin.legacy;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;

//? if <1.21 {
/*import dev.deftu.resowolution.render.WorldScaler;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

@Mixin(Minecraft.class)
public abstract class MinecraftFrameStartMixin {
    //? if <1.21 {
    /*@Inject(method = "runGame", at = @At("HEAD"))
    private void resowolution$beforeFrame(CallbackInfo ci) {
        WorldScaler.beforeFrame();
    }
    *///?}
}
