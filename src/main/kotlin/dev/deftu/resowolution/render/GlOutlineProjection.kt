package dev.deftu.resowolution.render

//? if >=1.21 && <1.21.11 {
/*import com.mojang.blaze3d.platform.GlStateManager
import com.mojang.blaze3d.systems.RenderSystem
import dev.deftu.resowolution.temporal.TemporalFrame
import net.minecraft.client.Minecraft
import org.joml.Matrix4f

object OutlineProjection {
    private val matrix = Matrix4f()
    private var unjitteredDraw = false

    // Binding the full-size outline target keeps the scaled world viewport, so the viewport is set here.
    @JvmStatic
    fun beginDraw() {
        if (!WorldScaler.isSwapped) return
        val outline = Minecraft.getInstance().levelRenderer.entityTarget() ?: return
        GlStateManager._viewport(0, 0, outline.width, outline.height)
        if (!outlineJittered()) return
        val projection = RenderSystem.getProjectionMatrix()
        matrix.set(projection)
        projection.set(TemporalFrame.projection)
        unjitteredDraw = true
    }

    @JvmStatic
    fun endDraw() {
        if (!WorldScaler.isSwapped) return
        val main = RenderTargets.mainRenderTarget()
        GlStateManager._viewport(0, 0, main.viewWidth, main.viewHeight)
        if (!unjitteredDraw) return
        unjitteredDraw = false
        RenderSystem.getProjectionMatrix().set(matrix)
    }
}
*///?}
