package dev.deftu.resowolution.render

internal object FrameGpuTimer {
    private const val SLOTS = 8
    // Reading a GpuQueryPool result allocates, so results are polled, not read every frame. 8 slots cover 320 FPS between reads.
    private const val POLL_NANOS = 25_000_000L
    private const val STALE_NANOS = 1_000_000_000L

    private val queries = TimestampQueries(SLOTS)
    private val pending = BooleanArray(SLOTS)
    private var writeSlot = 0
    private var readSlot = 0
    private var open = false
    private var polledAt = 0L
    private var lastBeginNanos = 0L

    /** Call at the start of the world pass, before the controller's `onFrame`. */
    fun begin(controller: DynamicResolutionController, nowNanos: Long) {
        if (!queries.ensure()) return
        if (nowNanos - lastBeginNanos > STALE_NANOS) {
            drop()
        }

        lastBeginNanos = nowNanos
        if (nowNanos - polledAt >= POLL_NANOS) {
            polledAt = nowNanos
            collect(controller, nowNanos)
        }

        if (pending[writeSlot]) return
        queries.writeStart(writeSlot)
        open = true
    }

    /** Call once the upscaled image is in the main target. */
    fun end() {
        if (!open) return
        open = false
        queries.writeEnd(writeSlot)
        pending[writeSlot] = true
        writeSlot = (writeSlot + 1) % SLOTS
    }

    // Slots that sat unread across a pause hold times from before it, which would read as a fresh sample.
    private fun drop() {
        pending.fill(false)
        readSlot = writeSlot
        open = false
    }

    private fun collect(controller: DynamicResolutionController, nowNanos: Long) {
        while (pending[readSlot]) {
            val ticks = queries.elapsedTicks(readSlot)
            if (ticks == TimestampQueries.NOT_READY) return
            pending[readSlot] = false
            readSlot = (readSlot + 1) % SLOTS
            if (ticks >= 0) {
                controller.recordGpuTime(nowNanos, (ticks * queries.nanosPerTick).toLong())
            }
        }
    }
}
