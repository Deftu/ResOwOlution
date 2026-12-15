package dev.deftu.resowolution.util

import java.util.Locale

object DebugNumbers {
    fun millis(value: Double): String = String.format(Locale.ROOT, "%.2f", value)
}
