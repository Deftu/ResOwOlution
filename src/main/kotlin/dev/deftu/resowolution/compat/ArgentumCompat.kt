//? if <1.21 {
/*package dev.deftu.resowolution.compat

import dev.rdh.argentum.api.render.framebuffer.MainFramebuffer
import net.fabricmc.loader.api.FabricLoader

object ArgentumCompat {
    private val isLoaded = FabricLoader.getInstance().isModLoaded("argentum")

    @JvmStatic
    fun requestFramebuffer() {
        if (isLoaded) MainFramebuffer.request()
    }

    // Argentum picks direct rendering for the whole frame at its start, so a request here only covers
    // the next frame. A direct frame can't be scaled.
    @JvmStatic
    fun keepsFramebuffer(): Boolean {
        if (!isLoaded) return true
        MainFramebuffer.request()
        return !MainFramebuffer.isRenderingDirect()
    }
}
*///?}
