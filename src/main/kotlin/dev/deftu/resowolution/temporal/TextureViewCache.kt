package dev.deftu.resowolution.temporal

//? if >=1.21.11 {
import com.mojang.blaze3d.systems.RenderSystem

//? if >=26.3 {
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.api.textures.GpuTextureView
//?} else {
/*import com.mojang.blaze3d.textures.GpuTexture
import com.mojang.blaze3d.textures.GpuTextureView
*///?}

// Owns the view, which must be closed when the texture changes or the cache closes.
internal class TextureViewCache {
    private var view: GpuTextureView? = null
    private val holder = VulkanImage()

    fun image(backend: VulkanBackend, texture: GpuTexture?): VulkanImage? {
        if (texture == null || texture.isClosed) {
            close()
            return null
        }

        val cached = view
        if (cached == null || cached.isClosed || cached.texture() !== texture) {
            close()
            val device = RenderSystem.tryGetDevice() ?: return null
            view = device.createTextureView(texture)
        }

        return if (backend.image(texture, view, holder)) holder else null
    }

    fun close() {
        view?.close()
        view = null
    }
}
//?}
