package dev.deftu.resowolution.temporal

//? if >=1.21.11 {
import com.mojang.blaze3d.pipeline.RenderTarget
//?}

//? if >=26.3 {
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.api.textures.GpuTextureView
//?} else if >=1.21.11 {
/*import com.mojang.blaze3d.textures.GpuTexture
import com.mojang.blaze3d.textures.GpuTextureView
*///?}

interface VulkanBackend {
    val kind: VulkanBackendKind

    val deviceZeroToOne: Boolean?
        get() = null

    fun handles(): VulkanHandles?

    fun record(recorder: CommandRecorder): Int

    //? if >=1.21.11 {
    fun image(texture: GpuTexture?, view: GpuTextureView?, out: VulkanImage): Boolean

    fun outputImage(target: RenderTarget, out: VulkanImage): Boolean = image(target.colorTexture, target.colorTextureView, out)
    //?} else if <1.21 {
    /*fun image(texture: Int, out: VulkanImage): Boolean
    *///?}

    companion object {
        const val NOT_RECORDED = Int.MIN_VALUE
    }
}
