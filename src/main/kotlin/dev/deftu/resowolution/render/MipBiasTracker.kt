package dev.deftu.resowolution.render

internal class MipBiasTracker {
    private var scale = Float.NaN
    private var path: MipBiasPath? = null

    var bias = 0f
        private set

    fun update(scale: Float, path: MipBiasPath): Boolean {
        if (scale == this.scale && path == this.path) return false
        this.scale = scale
        this.path = path
        val next = MipBias.biasFor(scale, path)
        if (next == bias) return false
        bias = next
        return true
    }
}
