package dev.deftu.resowolution.temporal

class TaauHistory {
    private val tracker = HistoryResetTracker()
    private var renderWidth = 0
    private var renderHeight = 0
    private var displayWidth = 0
    private var displayHeight = 0

    fun shouldReset(
        renderWidth: Int,
        renderHeight: Int,
        displayWidth: Int,
        displayHeight: Int,
        level: Any?,
        dimension: Any?,
        x: Double,
        y: Double,
        z: Double,
    ): Boolean {
        val resized = renderWidth != this.renderWidth || renderHeight != this.renderHeight ||
            displayWidth != this.displayWidth || displayHeight != this.displayHeight
        this.renderWidth = renderWidth
        this.renderHeight = renderHeight
        this.displayWidth = displayWidth
        this.displayHeight = displayHeight
        return tracker.shouldReset(resized, level, dimension, x, y, z)
    }

    fun clear() {
        tracker.clear()
        renderWidth = 0
        renderHeight = 0
        displayWidth = 0
        displayHeight = 0
    }
}
