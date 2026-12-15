package dev.deftu.resowolution.bench

import dev.deftu.resowolution.render.QualityPreset
import dev.deftu.resowolution.temporal.UpscalerMode

class CaseSpec(
    val id: String,
    val name: String,
    val scene: BenchScene,
    val upscaler: UpscalerMode?,
    val preset: QualityPreset?,
    val entityMotion: Boolean? = null,
    val graphics: BenchGraphics = BenchGraphics.FANCY,
)
