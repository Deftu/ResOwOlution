package dev.deftu.resowolution.gui

import dev.deftu.resowolution.render.CompareDivider
import dev.deftu.resowolution.render.CompareView

//? if >=1.21 {
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
//?} else {
/*import net.minecraft.client.gui.screen.Screen
*///?}

//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor
//?} else if >=1.21 {
/*import net.minecraft.client.gui.GuiGraphics
*///?}

//? if >=1.21.11 {
import net.minecraft.client.input.MouseButtonEvent
//?}

//? if >=1.21 {
class CompareScreen : Screen(Component.translatable("resowolution.compare.title")) {
//?} else {
/*class CompareScreen : Screen() {
*///?}
    //? if >=26.4 {
    /*override fun extractRenderState(graphics: GuiGraphicsExtractor) {
        CompareOverlay.drawSnapshot(graphics, width, height)
    }

    override fun extractBackground(graphics: GuiGraphicsExtractor) {
    }
    *///?} else if >=26.1 {
    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, a: Float) {
        CompareOverlay.drawSnapshot(graphics, width, height)
    }

    override fun extractBackground(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, a: Float) {
    }
    //?} else if >=1.21 {
    /*override fun render(graphics: GuiGraphics, mouseX: Int, mouseY: Int, delta: Float) {
        CompareOverlay.drawSnapshot(graphics, width, height)
    }

    override fun renderBackground(graphics: GuiGraphics, mouseX: Int, mouseY: Int, delta: Float) {
    }
    *///?} else {
    /*override fun render(mouseX: Int, mouseY: Int, tickDelta: Float) {
        CompareOverlay.drawSnapshot(minecraft.textRenderer, width, height)
    }
    *///?}

    //? if >=1.21.11 {
    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean = moveDivider(event.x())

    override fun mouseDragged(event: MouseButtonEvent, dx: Double, dy: Double): Boolean = moveDivider(event.x())
    //?} else if >=1.21 {
    /*override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean = moveDivider(mouseX)

    override fun mouseDragged(mouseX: Double, mouseY: Double, button: Int, dx: Double, dy: Double): Boolean = moveDivider(mouseX)
    *///?} else {
    /*override fun mouseClicked(mouseX: Int, mouseY: Int, button: Int) {
        moveDivider(mouseX.toDouble())
    }

    override fun mouseDragged(mouseX: Int, mouseY: Int, button: Int, duration: Long) {
        moveDivider(mouseX.toDouble())
    }
    *///?}

    override fun removed() {
        super.removed()
        CompareView.closeSnapshot()
    }

    private fun moveDivider(mouseX: Double): Boolean {
        CompareView.snapshotFraction = CompareDivider.fractionAt(mouseX, width)
        return true
    }
}
