package dev.deftu.resowolution.render

import dev.deftu.resowolution.temporal.UpscalerMode

internal class OpaqueDepthFrames {
    var isArmed = false
        private set
    private var captured = false

    fun begin(temporalPass: Boolean, shaderPack: Boolean) {
        isArmed = temporalPass && !shaderPack
        captured = false
    }

    fun claim(): Boolean {
        if (!isArmed) return false
        isArmed = false
        captured = true
        return true
    }

    fun finish(): Boolean {
        val result = captured
        isArmed = false
        captured = false
        return result
    }

    companion object {
        fun keepsTexture(enabled: Boolean, mode: UpscalerMode, shaderPack: Boolean): Boolean =
            enabled && mode != UpscalerMode.SPATIAL && !shaderPack

        // Anything that changes depth after the copy changes color too, so TAA's color check covers it.
        // Vendor upscalers build their reactive mask from depth.
        fun needsDepth(vendorPass: Boolean, colorCopied: Boolean): Boolean = vendorPass || !colorCopied

        fun needsAllocation(width: Int, height: Int, sameFormat: Boolean, sourceWidth: Int, sourceHeight: Int): Boolean =
            !sameFormat || width != sourceWidth || height != sourceHeight
    }
}
