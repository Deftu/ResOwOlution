package dev.deftu.resowolution.render

import dev.deftu.resowolution.ResOwOlution
import dev.deftu.resowolution.compat.IrisCompat
import net.minecraft.client.Minecraft

//? if >=1.21 {
import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.pipeline.TextureTarget
import com.mojang.blaze3d.systems.RenderSystem
//?} else {
/*import net.minecraft.client.render.pipeline.RenderTarget
import net.minecraft.client.render.platform.GLX
import org.lwjgl.opengl.GL11
*///?}

//? if =1.21.11 {
/*import dev.deftu.resowolution.temporal.vulkanmod.VulkanModTargets
*///?}

//? if >=26.3 {
import com.mojang.renderpearl.api.GpuFormat
import com.mojang.renderpearl.api.textures.GpuTexture
//?} else if >=26.2 {
/*import com.mojang.blaze3d.GpuFormat
import com.mojang.blaze3d.textures.GpuTexture
*///?} else if >=1.21.11 {
/*import com.mojang.blaze3d.textures.GpuTexture
*///?}

//? if >=1.21.11 {
typealias TextureHandle = GpuTexture
typealias OptionalTexture = GpuTexture?
val NO_TEXTURE: OptionalTexture = null
//?} else {
/*typealias TextureHandle = Int
typealias OptionalTexture = Int
const val NO_TEXTURE: OptionalTexture = 0
*///?}

object RenderTargets {
    private const val LABEL = "${ResOwOlution.NAME} world"

    @JvmStatic
    val type: Class<RenderTarget> = RenderTarget::class.java

    fun create(width: Int, height: Int): RenderTarget {
        //? if >=26.3 {
        val target = TextureTarget(LABEL, width, height, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT)
        //?} else if >=26.2 {
        /*val target = TextureTarget(LABEL, width, height, true, GpuFormat.RGBA8_UNORM)
        *///?} else if >=1.21.11 {
        /*val target = TextureTarget(LABEL, width, height, true)
        *///?} else if >=1.21 {
        /*val target = TextureTarget(width, height, true, Minecraft.ON_OSX)
        *///?} else {
        /*val target = RenderTarget(width, height, true)
        *///?}
        IrisCompat.onScaledTargetChanged(target)
        return target
    }

    fun createColor(width: Int, height: Int): RenderTarget {
        //? if >=26.3 {
        return TextureTarget(LABEL, width, height, GpuFormat.RGBA8_UNORM, null)
        //?} else if >=26.2 {
        /*return TextureTarget(LABEL, width, height, false, GpuFormat.RGBA8_UNORM)
        *///?} else if >=1.21.11 {
        /*return TextureTarget(LABEL, width, height, false)
        *///?} else if >=1.21 {
        /*return TextureTarget(width, height, false, Minecraft.ON_OSX)
        *///?} else {
        /*return RenderTarget(width, height, false)
        *///?}
    }

    fun copyColor(source: RenderTarget, destination: RenderTarget): Boolean {
        //? if >=1.21.11 {
        //? if =1.21.11 {
        /*if (VulkanModTargets.isLoaded) return false
        *///?}
        val from = source.colorTexture ?: return false
        val to = destination.colorTexture ?: return false
        if (source.width != destination.width || source.height != destination.height || from.format != to.format) return false
        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(from, to, 0, 0, 0, 0, 0, source.width, source.height)
        return true
        //?} else {
        /*return false
        *///?}
    }

    fun mainRenderTarget(): RenderTarget {
        //? if >=26.2 {
        return Minecraft.getInstance().gameRenderer.mainRenderTarget()
        //?} else if >=1.21 {
        /*return Minecraft.getInstance().mainRenderTarget
        *///?} else {
        /*return Minecraft.getInstance().renderTarget
        *///?}
    }

    fun resize(target: RenderTarget, width: Int, height: Int) {
        //? if >=1.21.11 || <1.21 {
        target.resize(width, height)
        //?} else {
        /*target.resize(width, height, Minecraft.ON_OSX)
        *///?}
        IrisCompat.onScaledTargetChanged(target)
    }

    val maxTextureSize: Int by lazy(LazyThreadSafetyMode.NONE) { queryMaxTextureSize() }

    private fun queryMaxTextureSize(): Int {
        //? if >=26.2 {
        return RenderSystem.getDevice().deviceInfo.limits().maxTextureSize()
        //?} else if >=1.21.11 {
        /*return RenderSystem.getDevice().maxTextureSize
        *///?} else if >=1.21 {
        /*return RenderSystem.maxSupportedTextureSize()
        *///?} else {
        /*return GL11.glGetInteger(GL11.GL_MAX_TEXTURE_SIZE)
        *///?}
    }

    fun canScale(): Boolean {
        //? if >=1.21 {
        return true
        //?} else {
        /*// The fboEnable option turns framebuffers off without touching usePostProcess.
        return GLX.usePostProcess && GLX.useFbo()
        *///?}
    }

    fun resizeWorldTargets() {
        IrisCompat.onScaleChanged()
        //? if >=1.21 {
        val minecraft = Minecraft.getInstance()
        minecraft.gameRenderer.resize(minecraft.window.width, minecraft.window.height)
        //?}
    }

    fun worldTargetsStale(scaledWidth: Int, scaledHeight: Int): Boolean {
        val target = scaledLevelTarget() ?: return false
        return target.width != scaledWidth || target.height != scaledHeight
    }

    // A resource reload recreates the 1.21.1 translucency target at window size, so it has to be checked.
    private fun scaledLevelTarget(): RenderTarget? {
        //? if =1.21.1 {
        /*return Minecraft.getInstance().levelRenderer.translucentTarget
        *///?} else {
        return null
        //?}
    }
}
