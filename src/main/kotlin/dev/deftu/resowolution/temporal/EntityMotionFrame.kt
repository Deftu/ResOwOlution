package dev.deftu.resowolution.temporal

object EntityMotionFrame {
    const val TAAU_VARIANTS = 64

    fun taauVariant(handMask: Boolean, reactive: Boolean, objectMotion: Boolean, fastHistory: Boolean, dualOutput: Boolean, colorReactive: Boolean): Int =
        (if (handMask) 1 else 0) or (if (reactive) 2 else 0) or (if (objectMotion) 4 else 0) or (if (fastHistory) 8 else 0) or
            (if (dualOutput) 16 else 0) or (if (colorReactive) 32 else 0)

    fun legacyDeltaTicks(paused: Boolean, ticksThisFrame: Int, partialTick: Float, previousPartialTick: Float): Float =
        if (paused) 0f else (ticksThisFrame + partialTick - previousPartialTick).coerceAtLeast(0f)
}
