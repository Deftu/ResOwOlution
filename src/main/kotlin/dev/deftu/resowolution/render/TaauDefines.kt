package dev.deftu.resowolution.render

object TaauDefines {
    const val HAND_MASK = "HAND_MASK"
    const val REACTIVE_MASK = "REACTIVE_MASK"
    const val OBJECT_MOTION = "OBJECT_MOTION"
    const val DECODE_PACKED = "DECODE_PACKED"
    const val FAST_HISTORY = "FAST_HISTORY"
    const val DUAL_OUTPUT = "DUAL_OUTPUT"
    const val COLOR_REACTIVE = "COLOR_REACTIVE"

    inline fun forEach(
        handMask: Boolean,
        reactive: Boolean,
        objectMotion: Boolean,
        packed: Boolean,
        fastHistory: Boolean,
        dualOutput: Boolean,
        colorReactive: Boolean,
        action: (String) -> Unit,
    ) {
        if (handMask) action(HAND_MASK)
        if (reactive) action(REACTIVE_MASK)
        if (objectMotion) action(OBJECT_MOTION)
        if (objectMotion && packed) action(DECODE_PACKED)
        if (fastHistory) action(FAST_HISTORY)
        if (dualOutput) action(DUAL_OUTPUT)
        if (colorReactive) action(COLOR_REACTIVE)
    }
}
