package dev.deftu.resowolution.mixin.legacy.cera;

//? if <1.21 {
/*import com.ventooth.swansong.gl.GLFramebuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

// Cera 1.3.2 renamed the sufrace package to surface.
@Pseudo
@Mixin(targets = {"com.ventooth.swansong.sufrace.Framebuffer", "com.ventooth.swansong.surface.Framebuffer"}, remap = false)
public interface FramebufferAccessor {
    @Accessor(value = "framebuffer", remap = false)
    GLFramebuffer resowolution$getFramebuffer();
}
*///?}
