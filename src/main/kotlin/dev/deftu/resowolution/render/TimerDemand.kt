package dev.deftu.resowolution.render

internal class TimerDemand(private val holdNanos: Long) {
    private var requested = false
    private var requestedAt = 0L

    fun request(nowNanos: Long) {
        requested = true
        requestedAt = nowNanos
    }

    fun isWanted(nowNanos: Long): Boolean = requested && nowNanos - requestedAt < holdNanos
}
