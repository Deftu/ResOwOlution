package dev.deftu.resowolution.gui

import dev.deftu.resowolution.render.CompareDivider
import dev.deftu.resowolution.render.CompareView
import dev.deftu.resowolution.render.SnapshotPhase
import dev.deftu.resowolution.util.Translations
import net.minecraft.client.Minecraft

//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor
//?} else if >=1.21 {
/*import net.minecraft.client.gui.GuiGraphics
*///?} else {
/*import net.minecraft.client.gui.GuiElement
import net.minecraft.client.render.TextRenderer
*///?}

// 1.8.9 draws GUI through static helpers, so the font stands in for the canvas.
//? if >=26.1 {
typealias GuiCanvas = GuiGraphicsExtractor
//?} else if >=1.21 {
/*typealias GuiCanvas = GuiGraphics
*///?} else {
/*typealias GuiCanvas = TextRenderer
*///?}

object CompareOverlay {
    private const val MARGIN = 6
    private const val PADDING = 2
    private const val LINE_HEIGHT = 9
    private const val TEXT_COLOR = -1
    private const val DIVIDER_COLOR = -1
    private const val BACKDROP_COLOR = 0x90000000.toInt()

    private val keys = arrayOf(
        CompareView.STRETCHED,
        CompareView.UPSCALED,
        CompareView.NATIVE,
        CompareView.CAPTURING,
        CompareView.NOTHING_TO_COMPARE,
        CompareView.NO_SHADER_PACKS,
        CompareView.SNAPSHOT_FAILED,
        CompareView.SNAPSHOT_HINT,
    )
    private val texts = arrayOfNulls<String>(keys.size)
    private val widths = IntArray(keys.size) { -1 }
    private var language: Any? = null

    @JvmStatic
    fun drawHud(canvas: GuiCanvas, width: Int, height: Int) {
        val message = CompareView.message
        if (message != null && !CompareView.messageExpired(System.nanoTime())) {
            centered(canvas, message, width, MARGIN)
            return
        }

        when (CompareView.phase) {
            SnapshotPhase.NATIVE, SnapshotPhase.SETTLE -> centered(canvas, CompareView.CAPTURING, width, MARGIN)
            SnapshotPhase.SHOW -> {}
            SnapshotPhase.IDLE -> if (CompareView.isLive) {
                if (CompareView.consumeLiveDrawn()) {
                    split(canvas, width, height, CompareDivider.MIDDLE, CompareView.STRETCHED, CompareView.UPSCALED)
                } else {
                    centered(canvas, CompareView.NOTHING_TO_COMPARE, width, MARGIN)
                }
            }
        }
    }

    fun drawSnapshot(canvas: GuiCanvas, width: Int, height: Int) {
        split(canvas, width, height, CompareView.snapshotFraction, CompareView.NATIVE, CompareView.UPSCALED)
        centered(canvas, CompareView.SNAPSHOT_HINT, width, MARGIN)
    }

    private fun split(canvas: GuiCanvas, width: Int, height: Int, fraction: Float, leftKey: String, rightKey: String) {
        val divider = CompareDivider.splitPixel(fraction, width).coerceAtMost(width - 1)
        fill(canvas, divider, 0, divider + 1, height, DIVIDER_COLOR)
        val y = height - MARGIN - LINE_HEIGHT
        val left = index(leftKey)
        val leftWidth = width(canvas, left)
        if (CompareDivider.leftLabelFits(divider, leftWidth, MARGIN)) label(canvas, text(left), MARGIN, y, leftWidth)
        val right = index(rightKey)
        val rightWidth = width(canvas, right)
        if (CompareDivider.rightLabelFits(divider + 1, width, rightWidth, MARGIN)) {
            label(canvas, text(right), CompareDivider.rightLabelX(width, rightWidth, MARGIN), y, rightWidth)
        }
    }

    private fun centered(canvas: GuiCanvas, key: String, width: Int, y: Int) {
        val index = index(key)
        val textWidth = width(canvas, index)
        label(canvas, text(index), (width - textWidth) / 2, y, textWidth)
    }

    private fun label(canvas: GuiCanvas, text: String, x: Int, y: Int, textWidth: Int) {
        fill(canvas, x - PADDING, y - PADDING, x + textWidth + PADDING, y + LINE_HEIGHT + PADDING - 1, BACKDROP_COLOR)
        //? if >=26.1 {
        canvas.text(Minecraft.getInstance().font, text, x, y, TEXT_COLOR, true)
        //?} else if >=1.21 {
        /*canvas.drawString(Minecraft.getInstance().font, text, x, y, TEXT_COLOR, true)
        *///?} else {
        /*canvas.drawWithShadow(text, x.toFloat(), y.toFloat(), TEXT_COLOR)
        *///?}
    }

    private fun fill(canvas: GuiCanvas, x0: Int, y0: Int, x1: Int, y1: Int, color: Int) {
        //? if >=1.21 {
        canvas.fill(x0, y0, x1, y1, color)
        //?} else {
        /*GuiElement.fill(x0, y0, x1, y1, color)
        *///?}
    }

    private fun index(key: String): Int {
        val current = Translations.language()
        if (current !== language) {
            language = current
            texts.fill(null)
            widths.fill(-1)
        }

        return keys.indexOf(key)
    }

    private fun text(index: Int): String = texts[index] ?: Translations.get(keys[index]).also { texts[index] = it }

    private fun width(canvas: GuiCanvas, index: Int): Int {
        val cached = widths[index]
        if (cached >= 0) return cached
        return measure(canvas, text(index)).also { widths[index] = it }
    }

    private fun measure(canvas: GuiCanvas, text: String): Int {
        //? if >=1.21 {
        return Minecraft.getInstance().font.width(text)
        //?} else {
        /*return canvas.getWidth(text)
        *///?}
    }
}
