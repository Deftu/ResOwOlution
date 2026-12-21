package dev.deftu.resowolution.temporal

import dev.deftu.resowolution.util.TranslatedText

enum class TemporalStatus(noteKey: String?, val requestsDownload: Boolean = false) {
    OFF(null),
    ACTIVE(null),
    UNSCALED("resowolution.debug.status.unscaled"),
    NEEDS_VULKAN("resowolution.debug.status.needs_vulkan"),
    UNSUPPORTED("resowolution.debug.status.unsupported"),
    ADDON_NEEDED("resowolution.debug.status.addon_needed"),
    DOWNLOAD_NOT_APPROVED("resowolution.debug.status.download_not_approved"),
    DOWNLOAD_NEEDED("resowolution.debug.status.downloading", requestsDownload = true),
    DOWNLOADING("resowolution.debug.status.downloading"),
    DOWNLOAD_FAILED("resowolution.debug.status.download_failed"),
    RESTART_NEEDED("resowolution.debug.status.restart_needed"),
    PACK_TAA("resowolution.debug.status.pack_taa"),
    FAILED("resowolution.debug.status.failed"),
    ;

    private val noteText = noteKey?.let(::TranslatedText)

    val note: String?
        get() = noteText?.get()
}
