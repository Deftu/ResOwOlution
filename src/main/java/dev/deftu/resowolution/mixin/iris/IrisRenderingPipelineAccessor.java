package dev.deftu.resowolution.mixin.iris;

//? if >=1.21 {
import net.irisshaders.iris.targets.RenderTargets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.IrisRenderingPipeline", remap = false)
public interface IrisRenderingPipelineAccessor {
    @Accessor(value = "renderTargets", remap = false)
    RenderTargets resowolution$getRenderTargets();
}
//?}
