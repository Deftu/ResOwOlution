package dev.deftu.resowolution.temporal

import dev.deftu.resowolution.util.TranslatedText

enum class UpscalerMode(val provider: Int?) {
    SPATIAL(null),
    TAAU(null),
    FSR(NativeBridge.PROVIDER_FSR),
    XESS(NativeBridge.PROVIDER_XESS),
    DLSS(NativeBridge.PROVIDER_DLSS);

    private val text = TranslatedText("resowolution.upscaler." + name.lowercase())

    val key: String
        get() = text.key

    val displayName: String
        get() = text.get()
}
