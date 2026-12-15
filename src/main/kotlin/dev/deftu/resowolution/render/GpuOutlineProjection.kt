package dev.deftu.resowolution.render

//? if >=1.21.11 {
import com.mojang.blaze3d.ProjectionType
import com.mojang.blaze3d.systems.RenderSystem
import org.joml.Matrix4f

//? if >=26.3 {
import com.mojang.renderpearl.api.buffers.GpuBufferSlice
//?} else {
/*import com.mojang.blaze3d.buffers.GpuBufferSlice
*///?}

//? if >=26.1 {
import net.minecraft.client.renderer.ProjectionMatrixBuffer
//?} else {
/*import net.minecraft.client.renderer.PerspectiveProjectionMatrixBuffer as ProjectionMatrixBuffer
*///?}

object OutlineProjection {
    private val matrix = Matrix4f()
    private val buffer by lazy(LazyThreadSafetyMode.NONE) { ProjectionMatrixBuffer("ResOwOlution outline") }
    private var unjittered: GpuBufferSlice? = null
    private var previous: GpuBufferSlice? = null
    private var previousType = ProjectionType.PERSPECTIVE

    // Call before the world pass, while no render pass is open.
    @JvmStatic
    fun prepare(projection: FloatArray) {
        unjittered = buffer.getBuffer(matrix.set(projection))
    }

    @JvmStatic
    fun slice(): GpuBufferSlice? = if (outlineJittered()) unjittered else null

    @JvmStatic
    fun begin() {
        val slice = slice() ?: return
        previous = RenderSystem.getProjectionMatrixBuffer() ?: return
        previousType = RenderSystem.getProjectionType()
        RenderSystem.setProjectionMatrix(slice, ProjectionType.PERSPECTIVE)
    }

    @JvmStatic
    fun end() {
        val slice = previous ?: return
        previous = null
        RenderSystem.setProjectionMatrix(slice, previousType)
    }
}
//?}
