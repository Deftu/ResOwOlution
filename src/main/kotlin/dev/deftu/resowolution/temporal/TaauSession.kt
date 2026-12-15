package dev.deftu.resowolution.temporal

class TaauSession {
    private val history = TaauHistory()
    private var reset = true
    private var handMask = false

    val reprojection = FloatArray(16)
    var jitterNdcX = 0f
        private set
    var jitterNdcY = 0f
        private set
    var isActive = false
        private set
    val historyWeight: Float
        get() = if (reset) 0f else 1f

    fun begin(renderWidth: Int, renderHeight: Int, displayWidth: Int, displayHeight: Int, level: Any?, dimension: Any?, x: Double, y: Double, z: Double) {
        TemporalFrame.configure(renderWidth, renderHeight, displayWidth, displayHeight)
        TemporalFrame.jitterEnabled = true
        TemporalFrame.beginFrame()
        val jitter = TemporalFrame.jitterPixels
        jitterNdcX = TaauMath.jitterNdc(jitter.x, renderWidth)
        jitterNdcY = TaauMath.jitterNdc(jitter.y, renderHeight)

        if (history.shouldReset(renderWidth, renderHeight, displayWidth, displayHeight, level, dimension, x, y, z)) {
            reset = true
            TemporalFrame.resetHistory()
        }

        isActive = true
    }

    fun requestReset() {
        reset = true
    }

    fun useHandMask(present: Boolean) {
        if (present != handMask) reset = true
        handMask = present
    }

    fun prepare(): Boolean {
        if (!isActive || !TemporalFrame.recorded) return false
        if (!TaauMath.reprojection(TemporalFrame.viewProj, TemporalFrame.prevViewProj, reprojection)) {
            reset = true
        }

        return true
    }

    fun finish() {
        reset = false
    }

    fun deactivate() {
        if (!isActive) return
        isActive = false
        reset = true
        TemporalFrame.jitterEnabled = false
        history.clear()
    }
}
