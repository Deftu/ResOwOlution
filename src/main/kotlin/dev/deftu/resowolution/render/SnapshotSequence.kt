package dev.deftu.resowolution.render

class SnapshotSequence(private val nativeFrames: Int, private val settleFrames: Int, private val maxWaitFrames: Int) {
    var phase = SnapshotPhase.IDLE
        private set

    private var remaining = 0
    private var waited = 0

    val isCapturing: Boolean
        get() = phase == SnapshotPhase.NATIVE || phase == SnapshotPhase.SETTLE

    fun start(): Boolean {
        if (phase != SnapshotPhase.IDLE) return false
        enter(SnapshotPhase.NATIVE, nativeFrames)
        return true
    }

    fun onFrame(upscaled: Boolean): SnapshotStep {
        val counts = when (phase) {
            SnapshotPhase.NATIVE -> !upscaled
            SnapshotPhase.SETTLE -> upscaled
            else -> return SnapshotStep.NONE
        }

        if (counts) remaining--
        if (remaining <= 0) {
            return if (phase == SnapshotPhase.NATIVE) {
                enter(SnapshotPhase.SETTLE, settleFrames)
                SnapshotStep.CAPTURE_NATIVE
            } else {
                phase = SnapshotPhase.SHOW
                SnapshotStep.CAPTURE_UPSCALED
            }
        }

        if (++waited >= maxWaitFrames) {
            phase = SnapshotPhase.IDLE
            return SnapshotStep.GIVE_UP
        }

        return SnapshotStep.NONE
    }

    fun close() {
        phase = SnapshotPhase.IDLE
    }

    private fun enter(next: SnapshotPhase, frames: Int) {
        phase = next
        remaining = frames
        waited = 0
    }
}
