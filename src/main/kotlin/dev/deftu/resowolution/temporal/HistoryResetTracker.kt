package dev.deftu.resowolution.temporal

import java.lang.ref.WeakReference

class HistoryResetTracker {
    private var initialized = false
    private var level: WeakReference<Any>? = null
    private var dimension: Any? = null
    private var x = 0.0
    private var y = 0.0
    private var z = 0.0

    fun shouldReset(contextChanged: Boolean, level: Any?, dimension: Any?, x: Double, y: Double, z: Double): Boolean {
        val tracked = this.level
        val levelChanged = if (level == null) tracked != null else tracked?.get() !== level
        val dx = x - this.x
        val dy = y - this.y
        val dz = z - this.z
        val reset = !initialized || contextChanged || levelChanged || dimension != this.dimension ||
            dx * dx + dy * dy + dz * dz > TELEPORT_DISTANCE * TELEPORT_DISTANCE

        initialized = true
        if (levelChanged) {
            this.level = if (level == null) null else WeakReference(level)
        }
        this.dimension = dimension
        this.x = x
        this.y = y
        this.z = z
        return reset
    }

    fun clear() {
        initialized = false
        level = null
        dimension = null
    }

    private companion object {
        const val TELEPORT_DISTANCE = 8.0
    }
}
