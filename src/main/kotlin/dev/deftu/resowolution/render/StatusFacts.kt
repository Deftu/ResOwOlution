package dev.deftu.resowolution.render

import dev.deftu.resowolution.temporal.TemporalStatus
import dev.deftu.resowolution.temporal.UpscalerMode

// A plain value holder, always built with named arguments.
@Suppress("LongParameterList")
class StatusFacts(
    val enabled: Boolean,
    val inWorld: Boolean,
    val canScale: Boolean,
    val scale: Float,
    val renderWidth: Int,
    val renderHeight: Int,
    val outputWidth: Int,
    val outputHeight: Int,
    val upscaler: UpscalerMode,
    val filterName: String,
    val nativeAa: Boolean,
    val temporal: TemporalStatus,
    val taaActive: Boolean,
    val taaIdleTicks: Int,
    val anaglyph: Boolean,
    val dynamic: Boolean,
    val minScale: Int,
    val maxScale: Int,
    val targetFps: Int,
    val vulkanSupported: Boolean = true,
    val polydiumVulkan: Boolean = true,
    val dlssAddonInstalled: Boolean = true,
)
