package dev.deftu.resowolution.render

//? if >=1.21 {
import com.mojang.blaze3d.pipeline.RenderTarget
//?} else {
/*import net.minecraft.client.render.pipeline.RenderTarget
*///?}

//? if <1.21.11 {
/*import java.nio.ByteBuffer
import org.lwjgl.opengl.GL11
*///?}

//? if >=1.21.11 {
import com.mojang.blaze3d.systems.RenderSystem
//?}

//? if =1.21.11 {
/*import dev.deftu.resowolution.temporal.vulkanmod.VulkanModTargets
*///?}

//? if >=26.3 {
import com.mojang.renderpearl.api.textures.GpuTexture
//?} else if >=1.21.11 {
/*import com.mojang.blaze3d.textures.GpuTexture
*///?}

internal class ColorCopy(private val label: String) {
    private var store: ColorStore? = null
    private var width = 0
    private var height = 0

    val texture: OptionalTexture
        get() {
            val current = store
            return if (current == null) NO_TEXTURE else current.colorHandle
        }

    fun copy(source: RenderTarget): Boolean {
        val width = source.width
        val height = source.height
        val existing = store
        val target = if (existing == null || !sameColorFormat(existing, source) || this.width != width || this.height != height) {
            allocateColor(existing, label, source, width, height)?.also {
                store = it
                this.width = width
                this.height = height
            } ?: return false
        } else {
            existing
        }

        return copyColor(source, target, width, height)
    }

    fun release() {
        store?.let(::deleteColor)
        store = null
        width = 0
        height = 0
    }
}

//? if >=1.21.11 {
private typealias ColorStore = GpuTexture

private const val COLOR_USAGE = GpuTexture.USAGE_COPY_DST or GpuTexture.USAGE_TEXTURE_BINDING

private val ColorStore.colorHandle: TextureHandle get() = this
private fun sameColorFormat(store: ColorStore, source: RenderTarget): Boolean = store.format == source.colorTexture?.format
private fun deleteColor(store: ColorStore) = store.close()

private fun allocateColor(existing: ColorStore?, label: String, source: RenderTarget, width: Int, height: Int): ColorStore? {
    val color = source.colorTexture ?: return null
    existing?.close()
    return RenderSystem.getDevice().createTexture(label, COLOR_USAGE, color.format, width, height, 1, 1)
}

private fun copyColor(source: RenderTarget, store: ColorStore, width: Int, height: Int): Boolean {
    val color = source.colorTexture ?: return false
    //? if =1.21.11 {
    /*if (VulkanModTargets.isLoaded) return false
    *///?}
    RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(color, store, 0, 0, 0, 0, 0, width, height)
    return true
}
//?} else {
/*private typealias ColorStore = Int

private val ColorStore.colorHandle: TextureHandle get() = this
private fun sameColorFormat(store: ColorStore, source: RenderTarget): Boolean = true
private fun deleteColor(store: ColorStore) = GlShim.deleteTexture(store)

private fun allocateColor(existing: ColorStore?, label: String, source: RenderTarget, width: Int, height: Int): ColorStore {
    val texture = existing ?: GlShim.genTexture()
    val previous = GlShim.previousBinding()
    GlShim.bindTexture(texture)
    GlShim.setFilter(GL11.GL_NEAREST)
    GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, width, height, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, null as ByteBuffer?)
    GlShim.bindTexture(previous)
    return texture
}

// glCopyTexSubImage2D reads the bound framebuffer, so the source is bound first.
private fun copyColor(source: RenderTarget, store: ColorStore, width: Int, height: Int): Boolean {
    source.bindWrite(false)
    val previous = GlShim.previousBinding()
    GlShim.bindTexture(store)
    GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height)
    GlShim.bindTexture(previous)
    return true
}
*///?}
