package dev.deftu.resowolution.temporal

import kotlin.math.atan

object TemporalFrame {
    private val NO_JITTER = JitterOffset(0f, 0f)

    var jitterEnabled: Boolean = false

    var recorded: Boolean = false
        private set

    private var renderWidth = 0
    private var renderHeight = 0
    private var displayWidth = 0
    private var displayHeight = 0

    private var pixelOffsets: Array<JitterOffset> = arrayOf(NO_JITTER)
    private var clipOffsets = FloatArray(2)
    private var phase = -1

    val jitterPixels: JitterOffset
        get() = if (jitterEnabled && phase >= 0) pixelOffsets[phase] else NO_JITTER

    val jitterNdcX: Float
        get() = TaauMath.jitterNdc(jitterPixels.x, renderWidth)

    val jitterNdcY: Float
        get() = TaauMath.jitterNdc(jitterPixels.y, renderHeight)

    val viewProj = FloatArray(16)
    val prevViewProj = FloatArray(16)

    // Unjittered.
    val projection = FloatArray(16)

    val view = FloatArray(16)

    var near = 0f
        private set
    var far = 0f
        private set
    var fovY = 0f
        private set

    private val prevProjView = FloatArray(16)
    private val prevProjection = FloatArray(16)
    private val prevViewRotation = FloatArray(16)
    private var prevX = 0.0
    private var prevY = 0.0
    private var prevZ = 0.0
    private var hasHistory = false

    fun configure(renderWidth: Int, renderHeight: Int, displayWidth: Int, displayHeight: Int) {
        if (renderWidth == this.renderWidth && renderHeight == this.renderHeight &&
            displayWidth == this.displayWidth && displayHeight == this.displayHeight
        ) return

        this.renderWidth = renderWidth
        this.renderHeight = renderHeight
        this.displayWidth = displayWidth
        this.displayHeight = displayHeight

        val count = Jitter.phaseCount(renderWidth, displayWidth).coerceAtLeast(1)
        val clip = FloatArray(count * 2)
        pixelOffsets = Array(count) { index ->
            val raw = Jitter.offset(index, count)
            val offset = Jitter.toClipSpace(raw, renderWidth, renderHeight)
            clip[index * 2] = offset.x
            clip[index * 2 + 1] = offset.y
            JitterOffset(raw.x, -raw.y)
        }
        clipOffsets = clip
        phase = -1
        resetHistory()
    }

    fun beginFrame() {
        recorded = false
        phase = (phase + 1) % pixelOffsets.size
    }

    fun applyJitter(projection: FloatArray, out: FloatArray) {
        projection.copyInto(out)
        if (!jitterEnabled || phase < 0) return

        val x = clipOffsets[phase * 2]
        val y = clipOffsets[phase * 2 + 1]
        for (column in 0 until 4) {
            val base = column * 4
            out[base] += x * projection[base + 3]
            out[base + 1] += y * projection[base + 3]
        }
    }

    fun record(
        projection: FloatArray,
        viewRotation: FloatArray,
        cameraX: Double,
        cameraY: Double,
        cameraZ: Double,
        near: Float,
        far: Float
    ) {
        EntityMotionMath.multiply(projection, viewRotation, viewProj)
        if (hasHistory) {
            EntityMotionMath.multiply(prevProjection, prevViewRotation, prevProjView)
            translate(prevProjView, (cameraX - prevX).toFloat(), (cameraY - prevY).toFloat(), (cameraZ - prevZ).toFloat(), prevViewProj)
        } else {
            viewProj.copyInto(prevViewProj)
        }

        projection.copyInto(prevProjection)
        projection.copyInto(this.projection)
        viewRotation.copyInto(prevViewRotation)
        viewRotation.copyInto(view)
        prevX = cameraX
        prevY = cameraY
        prevZ = cameraZ
        hasHistory = true
        recorded = true

        this.near = near
        this.far = far
        fovY = 2f * atan(1f / projection[5])
    }

    fun resetHistory() {
        hasHistory = false
    }

    private fun translate(a: FloatArray, x: Float, y: Float, z: Float, out: FloatArray) {
        a.copyInto(out, 0, 0, 12)
        for (row in 0 until 4) {
            out[12 + row] = a[row] * x + a[4 + row] * y + a[8 + row] * z + a[12 + row]
        }
    }
}
