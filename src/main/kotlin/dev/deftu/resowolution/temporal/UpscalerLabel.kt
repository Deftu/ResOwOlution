package dev.deftu.resowolution.temporal

import dev.deftu.resowolution.util.Translations

fun upscalerLabel(name: String, version: String?, nativeAa: Boolean): String {
    val base = if (version == null) name else "$name $version"
    return if (nativeAa) Translations.get("resowolution.debug.native_aa", base) else base
}
