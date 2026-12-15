package dev.deftu.resowolution.mixin.legacy.cera;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

//? if <1.21 {
/*import com.ventooth.swansong.shader.preprocessor.ShaderStage1Meta;
import org.spongepowered.asm.mixin.gen.Accessor;
*///?}

@Pseudo
@Mixin(targets = "com.ventooth.swansong.shader.preprocessor.ShaderPreprocessor$PreprocessorStage1Suspend", remap = false)
public interface PreprocessorStage1SuspendAccessor {
    //? if <1.21 {
    /*@Accessor(value = "meta", remap = false)
    ShaderStage1Meta resowolution$getMeta();
    *///?}
}
