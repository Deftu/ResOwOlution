package dev.deftu.resowolution.temporal

import kotlin.math.floor
import kotlin.math.pow

object Jitter {
    private const val BASE_PHASE_COUNT = 8f

    fun halton(index: Int, base: Int): Float {
        var f = 1f
        var result = 0f
        var current = index
        while (current > 0) {
            f /= base.toFloat()
            result += f * (current % base).toFloat()
            current = floor(current.toFloat() / base.toFloat()).toInt()
        }

        return result
    }

    fun phaseCount(renderWidth: Int, displayWidth: Int): Int =
        (BASE_PHASE_COUNT * (displayWidth.toFloat() / renderWidth).pow(2f)).toInt()

    fun offset(index: Int, phaseCount: Int): JitterOffset {
        val phase = index % phaseCount + 1
        return JitterOffset(halton(phase, 2) - 0.5f, halton(phase, 3) - 0.5f)
    }

    fun toClipSpace(jitter: JitterOffset, renderWidth: Int, renderHeight: Int): JitterOffset =
        JitterOffset(2f * jitter.x / renderWidth.toFloat(), -2f * jitter.y / renderHeight.toFloat())
}
