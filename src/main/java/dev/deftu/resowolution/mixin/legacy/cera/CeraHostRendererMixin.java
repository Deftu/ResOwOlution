package dev.deftu.resowolution.mixin.legacy.cera;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

//? if <1.21 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.deftu.resowolution.compat.CeraCompat;
import org.spongepowered.asm.mixin.injection.At;
*///?}

@Pseudo
@Mixin(targets = "dev.rdh.cera.modules.shaders.CeraHostRenderer", remap = false)
public class CeraHostRendererMixin {
    //? if <1.21 {
    /*@ModifyReturnValue(method = "renderQuality", at = @At("RETURN"), remap = false)
    private double resowolution$scaleRenderQuality(double original) {
        return CeraCompat.renderQuality(original);
    }
    *///?}
}
