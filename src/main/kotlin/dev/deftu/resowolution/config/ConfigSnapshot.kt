package dev.deftu.resowolution.config

import dev.deftu.resowolution.render.ScaleFilter
import dev.deftu.resowolution.render.TaauHistoryFilter
import dev.deftu.resowolution.temporal.DlssPreset
import dev.deftu.resowolution.temporal.FsrVersion
import dev.deftu.resowolution.temporal.NativeBridge
import dev.deftu.resowolution.temporal.UpscalerMode

// A plain value holder, always built with named arguments.
@Suppress("LongParameterList")
class ConfigSnapshot(
    val enabled: Boolean,
    val renderScale: Float,
    val nativeAa: Boolean,
    val upscaler: UpscalerMode,
    val fsrVersion: FsrVersion,
    val dlssPreset: DlssPreset,
    val entityMotion: Boolean,
    val textureDetailBoost: Boolean,
    val taauHistoryFilter: TaauHistoryFilter,
    val filter: ScaleFilter,
    val sharpness: Float,
    val dynamicResolution: Boolean,
    val targetFps: Float,
    val minScale: Float,
    val maxScale: Float,
    val preciseGuiScale: Boolean,
    val guiScale: Float,
    val approvedDownloads: Int,
    val revision: Int,
) {
    fun variant(provider: Int): Int = when (provider) {
        NativeBridge.PROVIDER_FSR -> fsrVersion.variant
        NativeBridge.PROVIDER_DLSS -> dlssPreset.variant
        else -> 0
    }

    fun downloadApproved(provider: Int): Boolean = approvedDownloads and NativeBridge.providerBit(provider) != 0
}
