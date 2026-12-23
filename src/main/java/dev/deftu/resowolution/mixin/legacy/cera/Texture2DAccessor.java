package dev.deftu.resowolution.mixin.legacy.cera;

//? if <1.21 {
/*import com.ventooth.swansong.gl.GLTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = {"com.ventooth.swansong.sufrace.Texture2D", "com.ventooth.swansong.surface.Texture2D"}, remap = false)
public interface Texture2DAccessor {
    @Accessor(value = "texture", remap = false)
    GLTexture resowolution$getTexture();

    @Accessor(value = "width", remap = false)
    int resowolution$getWidth();

    @Accessor(value = "height", remap = false)
    int resowolution$getHeight();
}
*///?}
