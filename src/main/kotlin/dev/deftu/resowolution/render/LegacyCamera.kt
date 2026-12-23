package dev.deftu.resowolution.render

//? if <1.21 {
/*import com.mojang.blaze3d.platform.GlStateManager
import dev.deftu.resowolution.temporal.TaauMath
import dev.deftu.resowolution.temporal.TemporalFrame
import net.minecraft.client.Minecraft
import org.lwjgl.BufferUtils
import org.lwjgl.opengl.GL11

object LegacyCamera {
    private const val NEAR = 0.05f

    private val projection = FloatArray(16)
    private val modelView = FloatArray(16)
    private val matrixBuffer = BufferUtils.createFloatBuffer(16)

    @JvmStatic
    fun applyJitter() {
        if (TemporalFrame.jitterEnabled) GlStateManager.translatef(TemporalFrame.jitterNdcX, TemporalFrame.jitterNdcY, 0f)
    }

    @JvmStatic
    fun capture(tickDelta: Float, far: Float) {
        if (!TemporalFrame.jitterEnabled) return
        val camera = Minecraft.getInstance().cameraEntity ?: return
        readMatrix(GL11.GL_PROJECTION_MATRIX, projection)
        readMatrix(GL11.GL_MODELVIEW_MATRIX, modelView)
        TaauMath.removeJitter(projection, TemporalFrame.jitterNdcX, TemporalFrame.jitterNdcY)
        TemporalFrame.record(
            projection,
            modelView,
            camera.xo + (camera.x - camera.xo) * tickDelta,
            camera.yo + (camera.y - camera.yo) * tickDelta,
            camera.zo + (camera.z - camera.zo) * tickDelta,
            NEAR,
            far,
        )
    }

    private fun readMatrix(name: Int, out: FloatArray) {
        matrixBuffer.clear()
        GlStateManager.getFloat(name, matrixBuffer)
        matrixBuffer.get(out)
    }
}
*///?}
