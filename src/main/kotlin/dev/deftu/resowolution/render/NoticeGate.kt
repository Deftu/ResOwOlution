package dev.deftu.resowolution.render

class NoticeGate(private val settleTicks: Int, keyCount: Int = 256) {
    private val shown = BooleanArray(keyCount)
    private var pending = NONE
    private var heldTicks = 0

    fun update(key: Int): Boolean {
        if (key != pending) {
            pending = key
            heldTicks = 0
        }

        if (key == NONE || shown[key]) return false
        heldTicks++
        if (heldTicks <= settleTicks) return false
        shown[key] = true
        return true
    }

    companion object {
        const val NONE = -1
    }
}
