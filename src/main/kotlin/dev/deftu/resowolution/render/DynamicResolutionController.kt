package dev.deftu.resowolution.render

import dev.deftu.resowolution.util.DebugNumbers.millis
import dev.deftu.resowolution.util.Translations
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong

class DynamicResolutionController(initialScale: Float = 100f) {
    private var scale = snap(initialScale)
    private var lastChangeNanos = UNSET
    private var lastEvaluationNanos = UNSET

    private val frames = SampleWindow()
    private val gpu = SampleWindow()

    private var debugMode = DEBUG_NONE
    private var debugTimeHundredths = 0L
    private var debugBudgetHundredths = 0L
    private var debugText: String? = null

    fun onFrame(
        frameTimeNanos: Long,
        nowNanos: Long,
        targetFps: Float,
        minScale: Float,
        maxScale: Float,
        shaderPack: Boolean = false,
    ): Float {
        val step = if (shaderPack) SHADER_PACK_STEP else STEP
        val cooldown = if (shaderPack) SHADER_PACK_COOLDOWN_NANOS else COOLDOWN_NANOS
        val upper = floorToStep(maxScale, step)
        val lower = ceilToStep(min(minScale, maxScale), step)
        val lo: Float
        val hi: Float
        if (lower > upper) {
            lo = snap(maxScale, step)
            hi = lo
        } else {
            lo = lower
            hi = upper
        }
        scale = floorToStep(scale, step).coerceIn(lo, hi)

        if (targetFps <= 0f) {
            return scale
        }

        frames.record(nowNanos, frameTimeNanos)
        gpu.prune(nowNanos)
        if (lastChangeNanos == UNSET) {
            lastChangeNanos = nowNanos
        }

        if (nowNanos - lastChangeNanos < cooldown || frames.count == 0) {
            return scale
        }

        if (lastEvaluationNanos != UNSET && nowNanos - lastEvaluationNanos < EVALUATION_INTERVAL_NANOS) {
            return scale
        }

        lastEvaluationNanos = nowNanos
        val budgetNanos = 1_000_000_000.0 / targetFps
        val frameNanos = frames.median()
        val frameRatio = frameNanos / budgetNanos
        val next: Float
        if (gpu.count >= MIN_GPU_SAMPLES) {
            val gpuNanos = gpu.median()
            val gpuRatio = gpuNanos / budgetNanos
            // Lowering the scale only saves GPU time, so a CPU-bound frame holds the scale.
            next = when {
                frameRatio > 1.0 && gpuRatio > 1.0 -> stepDown(min(frameRatio, gpuRatio), step, lo)
                frameRatio < HEADROOM && gpuRatio < HEADROOM -> min(hi, scale + step)
                else -> scale
            }
            setDebug(if (frameRatio > 1.0 && gpuRatio <= 1.0) DEBUG_CPU_BOUND else DEBUG_GPU, gpuNanos, budgetNanos)
        } else {
            next = when {
                frameRatio > 1.0 -> stepDown(frameRatio, step, lo)
                frameRatio < HEADROOM -> min(hi, scale + step)
                else -> scale
            }
            setDebug(DEBUG_FRAME, frameNanos, budgetNanos)
        }

        if (next != scale) {
            scale = next
            lastChangeNanos = nowNanos
            frames.clear()
            gpu.clear()
        }

        return scale
    }

    fun recordGpuTime(nowNanos: Long, gpuNanos: Long) {
        gpu.record(nowNanos, gpuNanos)
    }

    fun debugLine(): String? {
        debugText?.let { return it }
        if (debugMode == DEBUG_NONE) return null
        val time = millis(debugTimeHundredths / 100.0)
        val budget = millis(debugBudgetHundredths / 100.0)
        val text = when (debugMode) {
            DEBUG_GPU -> Translations.get("resowolution.debug.drs_gpu", time, budget)
            DEBUG_CPU_BOUND -> Translations.get("resowolution.debug.drs_cpu_bound", time, budget)
            else -> Translations.get("resowolution.debug.drs_frame", time, budget)
        }
        debugText = text
        return text
    }

    fun reset(scale: Float) {
        this.scale = snap(scale)
        lastChangeNanos = UNSET
        lastEvaluationNanos = UNSET
        frames.clear()
        gpu.clear()
        debugMode = DEBUG_NONE
        debugText = null
    }

    private fun stepDown(ratio: Double, step: Float, lo: Float): Float = when {
        ratio > 1.5 -> max(lo, scale - 3 * step)
        ratio > 1.25 -> max(lo, scale - 2 * step)
        else -> max(lo, scale - step)
    }

    private fun setDebug(mode: Int, timeNanos: Double, budgetNanos: Double) {
        val timeHundredths = (timeNanos / 10_000.0).roundToLong()
        val budgetHundredths = (budgetNanos / 10_000.0).roundToLong()
        if (mode == debugMode && timeHundredths == debugTimeHundredths && budgetHundredths == debugBudgetHundredths) return
        debugMode = mode
        debugTimeHundredths = timeHundredths
        debugBudgetHundredths = budgetHundredths
        debugText = null
    }

    private class SampleWindow {
        private var times = LongArray(INITIAL_CAPACITY)
        private var durations = LongArray(INITIAL_CAPACITY)
        private var scratch = LongArray(INITIAL_CAPACITY)
        private var head = 0
        var count = 0
            private set

        fun record(nowNanos: Long, durationNanos: Long) {
            prune(nowNanos)
            if (count == times.size) {
                grow()
            }

            val index = (head + count) % times.size
            times[index] = nowNanos
            durations[index] = durationNanos
            count++
        }

        fun prune(nowNanos: Long) {
            while (count > 0 && nowNanos - times[head] > WINDOW_NANOS) {
                head = (head + 1) % times.size
                count--
            }
        }

        fun clear() {
            count = 0
        }

        fun median(): Double {
            if (scratch.size < count) {
                scratch = LongArray(times.size)
            }

            for (i in 0 until count) {
                scratch[i] = durations[(head + i) % durations.size]
            }

            scratch.sort(0, count)
            val mid = count / 2
            return if (count % 2 == 1) {
                scratch[mid].toDouble()
            } else {
                (scratch[mid - 1] + scratch[mid]) / 2.0
            }
        }

        private fun grow() {
            val newTimes = LongArray(times.size * 2)
            val newDurations = LongArray(times.size * 2)
            for (i in 0 until count) {
                val index = (head + i) % times.size
                newTimes[i] = times[index]
                newDurations[i] = durations[index]
            }

            times = newTimes
            durations = newDurations
            head = 0
        }
    }

    private companion object {
        const val STEP = 5f
        const val SHADER_PACK_STEP = 10f
        const val HEADROOM = 0.85
        const val WINDOW_NANOS = 500_000_000L
        const val COOLDOWN_NANOS = 750_000_000L
        const val SHADER_PACK_COOLDOWN_NANOS = 3_000_000_000L
        const val EVALUATION_INTERVAL_NANOS = 100_000_000L
        const val INITIAL_CAPACITY = 128
        const val MIN_GPU_SAMPLES = 3
        const val UNSET = Long.MIN_VALUE

        const val DEBUG_NONE = 0
        const val DEBUG_FRAME = 1
        const val DEBUG_GPU = 2
        const val DEBUG_CPU_BOUND = 3

        fun snap(value: Float, step: Float = STEP): Float = max(step, (value / step).roundToInt() * step)

        fun ceilToStep(value: Float, step: Float): Float = max(step, ceil(value / step) * step)

        fun floorToStep(value: Float, step: Float): Float = max(step, floor(value / step) * step)
    }
}
