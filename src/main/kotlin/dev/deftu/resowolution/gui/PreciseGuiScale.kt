package dev.deftu.resowolution.gui

import dev.deftu.resowolution.config.ResOwOlutionConfig
import net.minecraft.client.Minecraft
import kotlin.math.ceil

//? if <1.21 {
/*import net.minecraft.client.render.Window
*///?}

object PreciseGuiScale {
    @JvmStatic
    val active: Boolean
        get() {
            val config = ResOwOlutionConfig.snapshot
            return config.enabled && config.preciseGuiScale
        }

    // False while another mod (e.g. Better Screens' container scale) has set its own scale mid-frame.
    @JvmStatic
    var applied = false

    @JvmStatic
    val scale: Float
        get() = ResOwOlutionConfig.snapshot.guiScale.coerceIn(0.5f, 8f)

    @JvmStatic
    val vanillaScale: Int
        get() = ceil(scale).toInt().coerceAtLeast(1)

    @JvmStatic
    fun scaledSize(size: Int): Int = ceil(size / scale.toDouble()).toInt()

    fun refresh() {
        val minecraft = Minecraft.getInstance() ?: return
        //? if >=1.21 {
        minecraft.execute {
        //?} else {
        /*minecraft.submit {
        *///?}
            //? if >=26.1 {
            minecraft.resizeGui()
            //?} else if >=1.21 {
            /*minecraft.resizeDisplay()
            *///?} else {
            /*val screen = minecraft.screen ?: return@submit
            val window = Window(minecraft)
            screen.resize(minecraft, window.width, window.height)
            *///?}
        }
    }
}
