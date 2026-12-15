package dev.deftu.resowolution.render

enum class QualityPreset(val scale: Float?, val nativeAa: Boolean = false) {
    CUSTOM(null),
    NATIVE_AA(100f, nativeAa = true),
    ULTRA_QUALITY(77f),
    QUALITY(67f),
    BALANCED(59f),
    PERFORMANCE(50f),
    ULTRA_PERFORMANCE(34f),
    NATIVE(100f),
    ;

    val key: String = "resowolution.preset." + name.lowercase()
}
