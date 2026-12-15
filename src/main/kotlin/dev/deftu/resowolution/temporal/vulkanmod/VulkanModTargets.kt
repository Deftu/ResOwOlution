package dev.deftu.resowolution.temporal.vulkanmod

//? if =1.21.11 {
/*import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.textures.GpuTexture
import com.mojang.blaze3d.textures.GpuTextureView
import net.fabricmc.loader.api.FabricLoader
import java.lang.ref.WeakReference

object VulkanModTargets {
    @JvmStatic
    val isLoaded: Boolean = FabricLoader.getInstance().isModLoaded("vulkanmod")

    @JvmStatic
    @Volatile
    var swapchainTransferDst: Boolean = false

    private val colorRef = WeakSlot<GpuTexture>()
    private val colorViewRef = WeakSlot<GpuTextureView>()
    private val depthRef = WeakSlot<GpuTexture>()

    @JvmStatic
    val worldColor: GpuTexture?
        get() = colorRef.get()

    @JvmStatic
    val worldColorView: GpuTextureView?
        get() = colorViewRef.get()

    @JvmStatic
    val worldDepth: GpuTexture?
        get() = depthRef.get()

    @JvmStatic
    val isRedirected: Boolean
        get() = activeColor() != null

    fun redirectTo(target: RenderTarget) {
        if (!isLoaded) return
        colorRef.set(target.colorTexture)
        colorViewRef.set(target.colorTextureView)
        depthRef.set(target.depthTexture)
    }

    fun release() {
        colorRef.clear()
        colorViewRef.clear()
        depthRef.clear()
    }

    @JvmStatic
    fun color(original: GpuTexture?): GpuTexture? = activeColor() ?: original

    @JvmStatic
    fun colorView(original: GpuTextureView?): GpuTextureView? = if (activeColor() != null) colorViewRef.get() else original

    @JvmStatic
    fun depth(original: GpuTexture?): GpuTexture? = if (activeColor() != null) depthRef.get() else original

    private fun activeColor(): GpuTexture? {
        val texture = colorRef.get() ?: return null
        if (texture.isClosed || colorViewRef.get()?.isClosed == true || depthRef.get()?.isClosed == true) {
            release()
            return null
        }

        return texture
    }

    private class WeakSlot<T : Any> {
        private var reference: WeakReference<T>? = null

        fun get(): T? = reference?.get()

        fun set(value: T?) {
            if (value == null) {
                reference = null
            } else if (reference?.get() !== value) {
                reference = WeakReference(value)
            }
        }

        fun clear() {
            reference = null
        }
    }
}
*///?}
