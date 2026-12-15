package dev.deftu.resowolution.mixin.iris;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

//? if >=1.21 {
import net.irisshaders.iris.targets.RenderTargets;
import org.spongepowered.asm.mixin.gen.Accessor;
//?}

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.IrisRenderingPipeline", remap = false)
public interface IrisRenderingPipelineAccessor {
    //? if >=1.21 {
    @Accessor(value = "renderTargets", remap = false)
    RenderTargets resowolution$getRenderTargets();
    //?}
}
