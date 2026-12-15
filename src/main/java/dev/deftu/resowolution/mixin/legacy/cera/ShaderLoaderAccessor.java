package dev.deftu.resowolution.mixin.legacy.cera;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

//? if <1.21 {
/*import it.unimi.dsi.fastutil.objects.ObjectList;
import org.spongepowered.asm.mixin.gen.Accessor;
*///?}

@Pseudo
@Mixin(targets = "com.ventooth.swansong.shader.loader.ShaderLoader", remap = false)
public interface ShaderLoaderAccessor {
    //? if <1.21 {
    /*@Accessor(value = "stage1", remap = false)
    ObjectList<?> resowolution$getStage1();
    *///?}
}
