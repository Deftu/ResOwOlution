package dev.deftu.resowolution.render

import dev.deftu.resowolution.compat.IrisCompat
import dev.deftu.resowolution.config.ResOwOlutionConfig
import dev.deftu.resowolution.temporal.TemporalStatus
import dev.deftu.resowolution.temporal.TemporalUpscaler
import dev.deftu.resowolution.temporal.UpscalerMode
import kotlin.math.log2

//? if <1.21 {
/*import dev.deftu.resowolution.compat.CeraCompat
*///?}

//? if >=26.3 {
import com.mojang.renderpearl.api.textures.GpuSampler
//?} else if >=1.21.11 {
/*import com.mojang.blaze3d.textures.GpuSampler
*///?}

object MipBias {
    private val tracker = MipBiasTracker()
    private var revision = 0
    private var samplerRevision = -1

    //? if <1.21.11 {
    /*private var legacyTexture = 0
    *///?}

    /** Added to the next Vulkan sampler's `mipLodBias` while the chunk sampler is being created. */
    @JvmField
    var pendingSamplerBias = 0f

    // The FSR 2 and DLSS guides specify log2(render / display) - 1; XeSS and FSR 1 specify the plain term.
    // Built-in TAA uses the plain term too: the extra stop flickers on pixel-art textures.
    internal fun mipBias(scale: Float, path: MipBiasPath): Float {
        if (scale >= 1f || scale <= 0f) return 0f
        val base = log2(scale)
        return when (path) {
            MipBiasPath.FSR, MipBiasPath.DLSS -> base - 1f
            MipBiasPath.SPATIAL, MipBiasPath.TAA, MipBiasPath.XESS -> base
        }
    }

    internal fun mipBiasPath(mode: UpscalerMode, vendorActive: Boolean, taauActive: Boolean): MipBiasPath = when {
        vendorActive && mode == UpscalerMode.FSR -> MipBiasPath.FSR
        vendorActive && mode == UpscalerMode.XESS -> MipBiasPath.XESS
        vendorActive && mode == UpscalerMode.DLSS -> MipBiasPath.DLSS
        taauActive -> MipBiasPath.TAA
        else -> MipBiasPath.SPATIAL
    }

    private fun update(): Float {
        val scale = if (!ResOwOlutionConfig.snapshot.textureDetailBoost || !WorldScaler.isSwapped || shaderPackActive()) 1f else WorldScaler.scale
        val mode = ResOwOlutionConfig.snapshot.upscaler
        val path = mipBiasPath(mode, TemporalUpscaler.status == TemporalStatus.ACTIVE, TaauUpscaler.isActive)
        if (tracker.update(scale, path)) revision++
        return tracker.bias
    }

    // Packs use their own LOD math and normal/specular atlases this bias doesn't reach, so layers would land on different mips.
    private fun shaderPackActive(): Boolean {
        //? if <1.21 {
        /*if (CeraCompat.isEngineActive) return true
        *///?}
        return IrisCompat.isShaderPackInUse
    }

    @JvmStatic
    fun beginLegacyWorld() {
        //? if <1.21.11 {
        /*val bias = update()
        if (bias == 0f) return
        val texture = GlShim.blockAtlasTexture()
        if (texture <= 0) return
        GlShim.setTextureLodBias(texture, bias)
        legacyTexture = texture
        *///?}
    }

    @JvmStatic
    fun endLegacyWorld() {
        //? if <1.21.11 {
        /*val texture = legacyTexture
        if (texture == 0) return
        legacyTexture = 0
        GlShim.setTextureLodBias(texture, 0f)
        *///?}
    }

    @JvmStatic
    fun chunkSamplerStale(): Boolean {
        update()
        return samplerRevision != revision
    }

    //? if >=1.21.11 {
    @JvmStatic
    fun beginChunkSampler() {
        pendingSamplerBias = clampSamplerLodBias(tracker.bias)
    }

    @JvmStatic
    fun finishChunkSampler(sampler: GpuSampler) {
        applyGlSamplerLodBias(sampler, tracker.bias)
        samplerRevision = revision
    }
    //?}
}
