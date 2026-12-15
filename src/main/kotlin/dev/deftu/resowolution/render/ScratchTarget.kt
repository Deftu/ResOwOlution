package dev.deftu.resowolution.render

//? if >=1.21 {
import com.mojang.blaze3d.pipeline.RenderTarget
//?} else {
/*import net.minecraft.client.render.pipeline.RenderTarget
*///?}

internal class ScratchTarget {
    private var target: RenderTarget? = null

    fun get(width: Int, height: Int): RenderTarget {
        val existing = target ?: return RenderTargets.createColor(width, height).also { target = it }
        if (existing.width != width || existing.height != height) {
            RenderTargets.resize(existing, width, height)
        }

        return existing
    }

    fun release() {
        target?.destroyBuffers()
        target = null
    }
}
