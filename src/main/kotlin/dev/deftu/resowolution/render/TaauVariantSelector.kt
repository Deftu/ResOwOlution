package dev.deftu.resowolution.render

import dev.deftu.resowolution.temporal.EntityMotionFrame

internal class TaauVariantSelector<T : Any>(private val builder: TaauVariantBuilder<T>, private val fallback: TaauFallback) {
    val cache = TaauVariantCache<T>()

    var variant = 0
        private set

    var fellBack = false
        private set

    fun select(handMask: Boolean, reactive: Boolean, objectMotion: Boolean, packed: Boolean, fastHistory: Boolean, dual: Boolean, colorReactive: Boolean): T? {
        fellBack = false
        val first = get(handMask, reactive, objectMotion, objectMotion && packed, fastHistory, dual, colorReactive)
        val dropMotion = fallback == TaauFallback.DROP_MOTION
        val droppable = if (dropMotion) objectMotion else dual
        if (!droppable || (first != null && builder.usable(variant, first))) return first

        fellBack = true
        return if (dropMotion) get(handMask, reactive, false, false, fastHistory, dual, colorReactive)
        else get(handMask, reactive, objectMotion, objectMotion && packed, fastHistory, false, colorReactive)
    }

    private fun get(handMask: Boolean, reactive: Boolean, objectMotion: Boolean, packed: Boolean, fastHistory: Boolean, dual: Boolean, colorReactive: Boolean): T? {
        variant = EntityMotionFrame.taauVariant(handMask, reactive, objectMotion, fastHistory, dual, colorReactive)
        return cache.getOrBuild(variant) { builder.build(handMask, reactive, objectMotion, packed, fastHistory, dual, colorReactive) }
    }
}
