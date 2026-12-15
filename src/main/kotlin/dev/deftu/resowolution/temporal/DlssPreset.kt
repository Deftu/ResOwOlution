package dev.deftu.resowolution.temporal

// Saved configs store the entry order.
enum class DlssPreset(val variant: Int) {
    AUTO(0),
    J(10),
    K(11),
    L(12),
    M(13);

    val key: String = "resowolution.dlss_preset." + name.lowercase()
}
