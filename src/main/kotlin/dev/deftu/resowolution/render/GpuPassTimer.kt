package dev.deftu.resowolution.render

import dev.deftu.resowolution.util.DebugNumbers
import dev.deftu.resowolution.util.Translations

internal class GpuPassTimer(private val label: String) {
    private val demand = TimerDemand(DEMAND_NANOS)
    private var text: String? = null
    private val queries = TimestampQueries(SLOTS)
    private var running = false
    private var open = false
    private var slot = 0
    private val written = BooleanArray(SLOTS)
    private var polledAt = 0L

    val debugText: String?
        get() {
            demand.request(System.nanoTime())
            return text
        }

    /** Negative when unknown. */
    var millis = -1.0
        get() {
            demand.request(System.nanoTime())
            return field
        }
        private set

    var revision = 0
        private set

    fun begin() {
        if (queries.failed) return
        val now = System.nanoTime()
        if (!demand.isWanted(now)) {
            if (running) stop()
            return
        }

        if (!queries.ensure()) return
        if (!running) {
            running = true
            polledAt = now
        } else if (now - polledAt >= POLL_NANOS) {
            polledAt = now
            collect()
        }

        slot = (slot + 1) % SLOTS
        written[slot] = false
        queries.writeStart(slot)
        open = true
    }

    fun end() {
        if (!open) return
        open = false
        queries.writeEnd(slot)
        written[slot] = true
    }

    // Slots written before a pause would read as a fresh sample once measuring resumes.
    private fun stop() {
        running = false
        written.fill(false)
        text = null
        millis = -1.0
    }

    fun release() {
        queries.release()
        running = false
        open = false
        written.fill(false)
        text = null
        millis = -1.0
    }

    // Each slot is read on its own: OpenGL reports an error for a query that was never written.
    private fun collect() {
        var total = 0.0
        var count = 0
        for (i in 0 until SLOTS) {
            if (!written[i]) continue
            val ticks = queries.elapsedTicks(i)
            if (ticks < 0) continue
            total += ticks * queries.nanosPerTick
            count++
        }

        millis = if (count == 0) -1.0 else total / count / 1_000_000.0
        revision++
        text = if (count == 0) null else Translations.get("resowolution.debug.gpu_time", label, DebugNumbers.millis(millis))
    }

    private companion object {
        const val SLOTS = 8
        const val POLL_NANOS = 500_000_000L
        const val DEMAND_NANOS = 2_000_000_000L
    }
}
