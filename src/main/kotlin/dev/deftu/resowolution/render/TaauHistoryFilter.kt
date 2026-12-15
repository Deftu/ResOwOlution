package dev.deftu.resowolution.render

enum class TaauHistoryFilter {
    SHARP,
    FAST;

    val key: String = "resowolution.taa_history_filter." + name.lowercase()
}
