package dev.deftu.resowolution.render

//? if >=1.21 {
import com.mojang.blaze3d.pipeline.RenderTarget
//?} else {
/*import com.mojang.blaze3d.pipeline.RenderTarget
*///?}

//? if <1.21.11 {
/*import org.lwjgl.opengl.GL11
*///?}

//? if >=1.21.11 {
import com.mojang.blaze3d.systems.RenderSystem
//?} else if >=1.21 {
/*import com.mojang.blaze3d.pipeline.TextureTarget
import net.minecraft.client.Minecraft
*///?}

//? if =1.21.11 {
/*import dev.deftu.resowolution.temporal.vulkanmod.VulkanModTargets
import dev.deftu.resowolution.temporal.vulkanmod.VulkanModVulkan
*///?}

//? if >=26.3 {
import com.mojang.renderpearl.api.textures.GpuTexture
//?} else if >=1.21.11 {
/*import com.mojang.blaze3d.textures.GpuTexture
*///?}

internal class DepthCopy(private val label: String) {
    private var store: DepthStore? = null
    private var width = 0
    private var height = 0

    val texture: OptionalTexture
        get() {
            val current = store
            return if (current == null) NO_TEXTURE else current.handle
        }

    /** Only valid after [copy] returned true. */
    val copiedTexture: TextureHandle
        get() = checkNotNull(store).handle

    fun canCopy(source: RenderTarget): Boolean = depthSource(source) != null

    /** Outside the copied rectangle, [texture] keeps older contents. */
    fun copy(source: RenderTarget, x: Int = 0, y: Int = 0, right: Int = Int.MAX_VALUE, bottom: Int = Int.MAX_VALUE): Boolean {
        val depth = depthSource(source) ?: return false
        val width = depth.copyWidth
        val height = depth.copyHeight
        val existing = store
        val target = if (existing == null || OpaqueDepthFrames.needsAllocation(this.width, this.height, existing.sameFormat(depth), width, height)) {
            allocateDepth(existing, label, depth, width, height).also {
                store = it
                this.width = width
                this.height = height
            }
        } else {
            existing
        }

        val left = x.coerceIn(0, width)
        val top = y.coerceIn(0, height)
        return copyDepth(depth, target, left, top, right.coerceIn(left, width) - left, bottom.coerceIn(top, height) - top)
    }

    fun release() {
        store?.let(::deleteDepth)
        store = null
        width = 0
        height = 0
    }
}

//? if >=1.21.11 {
private typealias DepthSource = GpuTexture
private typealias DepthStore = GpuTexture

private const val DEPTH_USAGE = GpuTexture.USAGE_COPY_DST or GpuTexture.USAGE_COPY_SRC or GpuTexture.USAGE_TEXTURE_BINDING or GpuTexture.USAGE_RENDER_ATTACHMENT

private val DepthSource.copyWidth: Int get() = getWidth(0)
private val DepthSource.copyHeight: Int get() = getHeight(0)
private val DepthStore.handle: TextureHandle get() = this
private fun DepthStore.sameFormat(depth: DepthSource): Boolean = format == depth.format
private fun deleteDepth(store: DepthStore) = store.close()
//?} else {
/*private typealias DepthSource = RenderTarget

private val DepthSource.copyWidth: Int get() = width
private val DepthSource.copyHeight: Int get() = height
private fun DepthStore.sameFormat(depth: DepthSource): Boolean = true
*///?}

//? if >=1.21 && <1.21.11 {
/*private typealias DepthStore = RenderTarget

private val DepthStore.handle: TextureHandle get() = depthTextureId
private fun deleteDepth(store: DepthStore) = store.destroyBuffers()
*///?} else if <1.21 {
/*private typealias DepthStore = Int

private val DepthStore.handle: TextureHandle get() = this
private fun deleteDepth(store: DepthStore) = GlShim.deleteTexture(store)
*///?}

private fun depthSource(target: RenderTarget): DepthSource? {
    //? if =1.21.11 {
    /*val depth = target.depthTexture ?: return null
    return if (!VulkanModTargets.isLoaded || depth.format != null) depth else null
    *///?} else if >=1.21.11 {
    return target.depthTexture
    //?} else if >=1.21 {
    /*return if (target.useDepth) target else null
    *///?} else {
    /*return target
    *///?}
}

private fun allocateDepth(existing: DepthStore?, label: String, depth: DepthSource, width: Int, height: Int): DepthStore {
    //? if >=1.21.11 {
    existing?.close()
    return RenderSystem.getDevice().createTexture(label, DEPTH_USAGE, depth.format, width, height, 1, 1)
    //?} else if >=1.21 {
    /*if (existing == null) return TextureTarget(width, height, true, Minecraft.ON_OSX)
    existing.resize(width, height, Minecraft.ON_OSX)
    return existing
    *///?} else {
    /*val texture = existing ?: GlShim.genTexture()
    val previous = GlShim.previousBinding()
    GlShim.bindTexture(texture)
    GlShim.allocateDepth24(width, height)
    GlShim.bindTexture(previous)
    return texture
    *///?}
}

// 1.21.1's blit and VulkanMod's copy always take the whole target.
private fun copyDepth(depth: DepthSource, store: DepthStore, x: Int, y: Int, width: Int, height: Int): Boolean {
    //? if >=1.21.11 {
    //? if =1.21.11 {
    /*if (VulkanModTargets.isLoaded) return VulkanModVulkan.copy(depth, store, depth.copyWidth, depth.copyHeight)
    *///?}
    if (width <= 0 || height <= 0) return true
    RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(depth, store, 0, x, y, x, y, width, height)
    //?} else if >=1.21 {
    /*store.copyDepthFrom(depth)
    depth.bindWrite(false)
    *///?} else {
    /*if (width <= 0 || height <= 0) return true
    depth.bindWrite(false)
    val previous = GlShim.previousBinding()
    GlShim.bindTexture(store)
    GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, x, y, x, y, width, height)
    GlShim.bindTexture(previous)
    *///?}
    return true
}
