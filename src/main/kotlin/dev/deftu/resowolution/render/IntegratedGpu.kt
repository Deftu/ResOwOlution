package dev.deftu.resowolution.render

import java.util.Locale

//? if >=26.3 {
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.renderpearl.api.device.DeviceType
//?} else if >=26.2 {
/*import com.mojang.blaze3d.systems.DeviceType
import com.mojang.blaze3d.systems.RenderSystem
*///?} else if >=1.21.11 {
/*import com.mojang.blaze3d.systems.RenderSystem
*///?} else {
/*import org.lwjgl.opengl.GL11
*///?}

object IntegratedGpu {
    private var cached: Boolean? = null

    // Call on the render thread after the device exists.
    @JvmStatic
    fun detect(): Boolean {
        cached?.let { return it }
        val integrated = runCatching { query() }.getOrDefault(false)
        cached = integrated
        return integrated
    }

    // AMD APUs are named like "Radeon(TM) Graphics" or "Radeon 780M Graphics"; its cards carry "RX" or "Pro".
    private fun guess(vendor: String, renderer: String): Boolean {
        val v = vendor.lowercase(Locale.ROOT)
        val r = renderer.lowercase(Locale.ROOT)
        return when {
            v.contains("intel") || r.startsWith("intel") -> !r.contains("arc")
            v.contains("apple") || r.startsWith("apple m") -> true
            v.contains("amd") || v.contains("ati ") || r.contains("radeon") ->
                r.contains("graphics") && !r.contains(" rx ") && !r.contains("radeon rx") && !r.contains(" pro ")
            else -> false
        }
    }

    private fun query(): Boolean {
        //? if >=26.2 {
        val info = RenderSystem.getDevice().deviceInfo
        // Only Vulkan reports the type reliably; otherwise the strings decide.
        return when (info.type()) {
            DeviceType.INTEGRATED -> true
            DeviceType.DISCRETE -> false
            else -> guess(info.vendorName(), info.name())
        }
        //?} else if >=1.21.11 {
        /*val device = RenderSystem.getDevice()
        return guess(device.vendor, device.renderer)
        *///?} else {
        /*return guess(GL11.glGetString(GL11.GL_VENDOR) ?: "", GL11.glGetString(GL11.GL_RENDERER) ?: "")
        *///?}
    }
}
