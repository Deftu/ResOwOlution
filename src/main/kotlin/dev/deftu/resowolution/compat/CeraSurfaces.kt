package dev.deftu.resowolution.compat

//? if <1.21 {
/*import com.ventooth.swansong.shader.DrawBuffers
import com.ventooth.swansong.shader.ShaderEngine
import dev.deftu.resowolution.mixin.legacy.cera.FramebufferAccessor
import dev.deftu.resowolution.mixin.legacy.cera.Texture2DAccessor
import java.lang.reflect.Field

// These fields have a different type before Cera 1.3.2, so reading them directly would only work on one side.
internal object CeraSurfaces {
    private val mcFramebuffer = field(ShaderEngine::class.java, "mcFramebuffer")
    private val depthTex0 = field(DrawBuffers::class.java, "depthTex0")
    private val depthTex1 = field(DrawBuffers::class.java, "depthTex1")
    private val depthTex2 = field(DrawBuffers::class.java, "depthTex2")

    fun mcFramebuffer(engine: Any) = mcFramebuffer.get(engine) as FramebufferAccessor?

    fun depthTex0(buffers: DrawBuffers) = depthTex0.get(buffers) as Texture2DAccessor

    fun depthTex1(buffers: DrawBuffers) = depthTex1.get(buffers) as Texture2DAccessor

    fun depthTex2(buffers: DrawBuffers) = depthTex2.get(buffers) as Texture2DAccessor

    private fun field(owner: Class<*>, name: String): Field = owner.getDeclaredField(name).apply { isAccessible = true }
}
*///?}
