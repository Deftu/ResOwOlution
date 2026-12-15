package dev.deftu.resowolution.temporal

internal class FrameContinuity {
    private var running = false

    fun begin(): Boolean {
        val continuing = running
        running = true
        return continuing
    }

    fun stop() {
        running = false
    }
}
