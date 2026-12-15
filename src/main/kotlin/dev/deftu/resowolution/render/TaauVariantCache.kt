package dev.deftu.resowolution.render

import dev.deftu.resowolution.ResOwOlution
import dev.deftu.resowolution.temporal.EntityMotionFrame

internal class TaauVariantCache<T : Any> {
    private val entries = arrayOfNulls<Any>(EntityMotionFrame.TAAU_VARIANTS)
    private val failed = BooleanArray(EntityMotionFrame.TAAU_VARIANTS)

    @Suppress("UNCHECKED_CAST")
    fun cached(variant: Int): T? = entries[variant] as T?

    fun hasFailed(variant: Int): Boolean = failed[variant]

    fun store(variant: Int, value: T): T {
        entries[variant] = value
        return value
    }

    fun fail(variant: Int, error: Throwable) {
        ResOwOlution.LOGGER.error("Couldn't build the temporal upscale pipeline", error)
        failed[variant] = true
    }

    fun clearFailures() {
        failed.fill(false)
    }

    @Suppress("UNCHECKED_CAST")
    fun release(each: (T) -> Unit) {
        for (i in entries.indices) {
            val entry = entries[i]
            if (entry != null) each(entry as T)
            entries[i] = null
        }

        clearFailures()
    }
}

internal inline fun <T : Any> TaauVariantCache<T>.getOrBuild(variant: Int, build: () -> T): T? {
    cached(variant)?.let { return it }
    if (hasFailed(variant)) return null
    val built = try {
        build()
    } catch (e: Throwable) {
        fail(variant, e)
        return null
    }

    return store(variant, built)
}
