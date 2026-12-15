package dev.deftu.resowolution.render

import dev.deftu.resowolution.ResOwOlution
import dev.deftu.resowolution.compat.IrisCompat
import dev.deftu.resowolution.config.ConfigSnapshot

//? if >=1.21 {
import com.mojang.blaze3d.pipeline.RenderTarget
//?} else {
/*import net.minecraft.client.render.pipeline.RenderTarget
*///?}

object OpaqueDepth {
    private val frames = OpaqueDepthFrames()
    private val depth = DepthCopy("${ResOwOlution.NAME} opaque depth")
    private val color = ColorCopy("${ResOwOlution.NAME} opaque color")
    private var main: RenderTarget? = null
    private var mask: ReactiveMask? = null
    private var colorCaptured = false
    private var depthCaptured = false
    private var vendorPass = false

    /** Scene color at the moment the opaque depth was taken. */
    val referenceColor: OptionalTexture
        get() = if (colorCaptured) color.texture else NO_TEXTURE

    @JvmStatic
    val isPending: Boolean
        get() = frames.isArmed && main != null

    fun beginFrame(main: RenderTarget?, temporalPass: Boolean, vendorPass: Boolean, config: ConfigSnapshot) {
        val shaderPack = IrisCompat.isShaderPackInUse
        this.main = main
        this.vendorPass = vendorPass
        colorCaptured = false
        depthCaptured = false
        frames.begin(main != null && temporalPass, shaderPack)
        if (!OpaqueDepthFrames.keepsTexture(config.enabled, config.upscaler, shaderPack)) {
            release()
        }
    }

    @JvmStatic
    fun capture() {
        val source = main ?: return
        if (!depth.canCopy(source) || !frames.claim()) return
        if (EntityMotion.isActive) {
            colorCaptured = color.copy(source)
        } else {
            color.release()
        }

        if (!OpaqueDepthFrames.needsDepth(vendorPass, colorCaptured)) {
            if (mask != null) {
                mask = null
                depth.release()
            }
            return
        }

        depthCaptured = depth.copy(source)
        if (!depthCaptured) {
            frames.finish()
            return
        }

        val texture = depth.copiedTexture
        val current = mask
        if (current == null || current.opaqueDepth != texture) {
            mask = ReactiveMask(texture)
        }
    }

    fun finish(): ReactiveMask? = if (frames.finish() && depthCaptured) mask else null

    fun release() {
        main = null
        mask = null
        colorCaptured = false
        depthCaptured = false
        frames.finish()
        depth.release()
        color.release()
    }
}
