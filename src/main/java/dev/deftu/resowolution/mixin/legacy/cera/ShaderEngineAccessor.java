package dev.deftu.resowolution.mixin.legacy.cera;

//? if <1.21 {
/*import com.ventooth.swansong.shader.DrawBuffers;
import com.ventooth.swansong.sufrace.Framebuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "com.ventooth.swansong.shader.ShaderEngine", remap = false)
public interface ShaderEngineAccessor {
    @Accessor(value = "buffers", remap = false)
    DrawBuffers resowolution$getBuffers();

    @Accessor(value = "mcFramebuffer", remap = false)
    Framebuffer resowolution$getMcFramebuffer();
}
*///?}
