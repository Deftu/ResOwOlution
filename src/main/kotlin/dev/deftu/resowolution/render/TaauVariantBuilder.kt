package dev.deftu.resowolution.render

internal interface TaauVariantBuilder<T : Any> {
    fun build(handMask: Boolean, reactive: Boolean, objectMotion: Boolean, packed: Boolean, fastHistory: Boolean, dual: Boolean, colorReactive: Boolean): T

    fun usable(variant: Int, value: T): Boolean = true
}
