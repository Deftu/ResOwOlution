package dev.deftu.resowolution.render

import kotlin.math.roundToInt

object CompareDivider {
    const val MIDDLE = 0.5f

    fun splitPixel(fraction: Float, width: Int): Int = (fraction * width).roundToInt().coerceIn(0, width)

    fun fractionAt(x: Double, width: Int): Float = if (width <= 0) MIDDLE else (x / width).toFloat().coerceIn(0f, 1f)

    fun leftLabelFits(split: Int, labelWidth: Int, margin: Int): Boolean = split >= labelWidth + margin * 2

    fun rightLabelFits(split: Int, width: Int, labelWidth: Int, margin: Int): Boolean = width - split >= labelWidth + margin * 2

    fun rightLabelX(width: Int, labelWidth: Int, margin: Int): Int = width - margin - labelWidth
}
