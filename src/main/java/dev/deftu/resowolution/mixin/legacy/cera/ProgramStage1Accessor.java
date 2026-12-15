package dev.deftu.resowolution.mixin.legacy.cera;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

//? if <1.21 {
/*import com.ventooth.swansong.shader.preprocessor.ShaderPreprocessor;
import org.spongepowered.asm.mixin.gen.Accessor;
*///?}

@Pseudo
@Mixin(targets = "com.ventooth.swansong.shader.loader.ShaderLoader$ProgramStage1", remap = false)
public interface ProgramStage1Accessor {
    //? if <1.21 {
    /*@Accessor(value = "vert", remap = false)
    ShaderPreprocessor.PreprocessorStage1Suspend resowolution$getVert();

    @Accessor(value = "geom", remap = false)
    ShaderPreprocessor.PreprocessorStage1Suspend resowolution$getGeom();

    @Accessor(value = "frag", remap = false)
    ShaderPreprocessor.PreprocessorStage1Suspend resowolution$getFrag();
    *///?}
}
