package dev.deftu.resowolution.render

import dev.deftu.resowolution.util.TranslatedText

enum class ScaleFilter {
    NEAREST,
    BILINEAR,
    BICUBIC,
    LANCZOS,
    FSR,
    NIS;

    private val text = TranslatedText("resowolution.filter." + name.lowercase())

    val key: String
        get() = text.key

    val displayName: String
        get() = text.get()

    val passes: List<UpscalePass>
        get() = when (this) {
            NEAREST, LANCZOS -> listOf(UpscalePass.upscale(ordinal, linearSampling = false))
            BILINEAR, BICUBIC -> listOf(UpscalePass.upscale(ordinal, linearSampling = true))
            FSR -> listOf(UpscalePass.FSR_EASU, UpscalePass.FSR_RCAS)
            NIS -> listOf(UpscalePass.NIS)
        }
}
