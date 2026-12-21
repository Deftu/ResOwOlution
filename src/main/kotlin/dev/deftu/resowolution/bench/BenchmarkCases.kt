package dev.deftu.resowolution.bench

import dev.deftu.resowolution.render.QualityPreset
import dev.deftu.resowolution.temporal.DlssAddon
import dev.deftu.resowolution.temporal.RuntimeState
import dev.deftu.resowolution.temporal.TemporalStatus
import dev.deftu.resowolution.temporal.UpscalerMode

object BenchmarkCases {
    const val OFF_ID = "off"
    const val TAA_STOPPED = "ResOwOlution TAA stopped running"
    const val UPSCALER_STOPPED = "The upscaler stopped running"

    val PRESETS: List<QualityPreset> = listOf(QualityPreset.NATIVE_AA, QualityPreset.QUALITY, QualityPreset.PERFORMANCE)

    fun upscalerCases(scene: BenchScene): List<CaseSpec> {
        val cases = ArrayList<CaseSpec>()
        cases += off(scene)
        for (mode in UpscalerMode.entries) {
            for (preset in PRESETS) cases += presetCase(scene, mode, preset)
        }
        cases += fabulous(scene)
        return cases
    }

    fun entityCases(): List<CaseSpec> {
        val cases = listOf(true, false).map { tracking ->
            val state = if (tracking) "on" else "off"
            CaseSpec(
                "taa-tracking-$state",
                "${upscalerName(UpscalerMode.TAAU)}, entity tracking $state",
                BenchScene.STATIC,
                UpscalerMode.TAAU,
                QualityPreset.QUALITY,
                entityMotion = tracking,
            )
        }

        return cases + fabulous(BenchScene.STATIC, cases[0])
    }

    const val NO_VULKAN_WARNING = "Not on the Vulkan renderer, so FSR, XeSS and DLSS were skipped."

    private val VENDORS = listOf(UpscalerMode.FSR, UpscalerMode.XESS, UpscalerMode.DLSS)

    fun stressCases(): List<CaseSpec> {
        val cases = ArrayList<CaseSpec>()
        cases += off(BenchScene.STATIC)
        cases += presetCase(BenchScene.STATIC, UpscalerMode.TAAU, QualityPreset.QUALITY)
        for (mode in VENDORS) cases += presetCase(BenchScene.STATIC, mode, QualityPreset.QUALITY)
        cases += fabulous(BenchScene.STATIC)
        return cases
    }

    fun requiredMods(spec: CaseSpec): Set<String> = if (spec.upscaler == UpscalerMode.DLSS) setOf(DlssAddon.MOD_ID) else emptySet()

    fun suiteWarning(spec: CaseSpec, vulkan: Boolean, repeat: Int): String? =
        if (spec.id == OFF_ID && spec.upscaler == null && repeat == 0 && !vulkan) NO_VULKAN_WARNING else null

    fun fixedReason(spec: CaseSpec, hasFabulous: Boolean): String? = when {
        spec.upscaler == UpscalerMode.SPATIAL && spec.preset?.nativeAa == true -> "Filter only does nothing at 100%, so this would match Off"
        spec.graphics == BenchGraphics.FABULOUS && !hasFabulous -> "This Minecraft version has no Fabulous graphics"
        else -> null
    }

    private fun off(scene: BenchScene) = CaseSpec(OFF_ID, "Off", scene, null, null)

    private fun presetCase(scene: BenchScene, mode: UpscalerMode, preset: QualityPreset) =
        CaseSpec("${upscalerId(mode)}-${presetId(preset)}", "${upscalerName(mode)}, ${presetName(preset)}", scene, mode, preset)

    private fun fabulous(scene: BenchScene, base: CaseSpec = presetCase(scene, UpscalerMode.TAAU, QualityPreset.QUALITY)) =
        CaseSpec("${base.id}-fabulous", "${base.name}, Fabulous graphics", scene, base.upscaler, base.preset, base.entityMotion, BenchGraphics.FABULOUS)

    fun unavailableReason(status: TemporalStatus, detail: String? = null): String? {
        val reason = when (status) {
            TemporalStatus.ACTIVE, TemporalStatus.UNSCALED -> return null
            TemporalStatus.OFF -> "ResOwOlution is still checking which upscalers work. Try again in a moment"
            TemporalStatus.NEEDS_VULKAN -> "Needs the Vulkan renderer"
            TemporalStatus.UNSUPPORTED -> "Not supported on this system or GPU"
            TemporalStatus.ADDON_NEEDED -> "Needs the ResOwOlution DLSS add-on"
            TemporalStatus.DOWNLOAD_NOT_APPROVED -> "Not downloaded yet. Click Download in the ResOwOlution settings"
            TemporalStatus.DOWNLOAD_NEEDED -> "Starting the download"
            TemporalStatus.DOWNLOADING -> "Still downloading"
            TemporalStatus.DOWNLOAD_FAILED -> "Download failed"
            TemporalStatus.RESTART_NEEDED -> "Needs a restart to finish installing"
            TemporalStatus.PACK_TAA -> "The shader pack uses its own TAA"
            TemporalStatus.FAILED -> "Failed to start"
        }

        return if (detail.isNullOrBlank()) reason else "$reason: $detail"
    }

    fun readiness(
        mode: UpscalerMode?,
        status: TemporalStatus,
        taaActive: Boolean,
        renderWidth: Int,
        renderHeight: Int,
        expectedWidth: Int,
        expectedHeight: Int,
    ): Readiness {
        if (mode == null || mode == UpscalerMode.SPATIAL) return Readiness.READY
        val sized = renderWidth == expectedWidth && renderHeight == expectedHeight
        if (mode == UpscalerMode.TAAU) {
            return when {
                taaActive && sized -> Readiness.READY
                status == TemporalStatus.PACK_TAA -> Readiness.FAILED
                else -> Readiness.WAITING
            }
        }

        return when (status) {
            TemporalStatus.ACTIVE -> if (sized) Readiness.READY else Readiness.WAITING
            TemporalStatus.OFF, TemporalStatus.DOWNLOAD_NEEDED, TemporalStatus.DOWNLOADING -> Readiness.WAITING
            else -> Readiness.FAILED
        }
    }

    fun stopReason(mode: UpscalerMode?, status: TemporalStatus, taaActive: Boolean): String? {
        if (mode == null || mode == UpscalerMode.SPATIAL) return null
        if (mode == UpscalerMode.TAAU) return if (taaActive) null else TAA_STOPPED
        if (status == TemporalStatus.ACTIVE) return null
        if (status == TemporalStatus.OFF) return UPSCALER_STOPPED
        return unavailableReason(status) ?: UPSCALER_STOPPED
    }

    fun systemInfo(vulkan: Boolean, nativeLoaded: Boolean, dlssAddon: Boolean, runtimes: List<RuntimeInfo>): Map<String, String> {
        val info = LinkedHashMap<String, String>()
        info["vulkan"] = yesNo(vulkan)
        info["native_library"] = yesNo(nativeLoaded)
        info["dlss_addon"] = yesNo(dlssAddon)
        for (runtime in runtimes) {
            info[runtime.id] = runtime.version ?: when (runtime.state) {
                RuntimeState.READY -> "installed"
                RuntimeState.MISSING -> "missing"
                RuntimeState.DOWNLOADING -> "downloading"
                RuntimeState.FAILED -> "download failed"
            }
        }

        return info
    }

    private fun yesNo(value: Boolean): String = if (value) "yes" else "no"

    private fun upscalerId(mode: UpscalerMode): String = when (mode) {
        UpscalerMode.SPATIAL -> "filter"
        UpscalerMode.TAAU -> "taa"
        UpscalerMode.FSR -> "fsr"
        UpscalerMode.XESS -> "xess"
        UpscalerMode.DLSS -> "dlss"
    }

    private fun presetId(preset: QualityPreset): String = preset.name.lowercase().replace('_', '-')

    // Case names stay English: they label benchmark results, not anything a player reads.
    private fun upscalerName(mode: UpscalerMode): String = when (mode) {
        UpscalerMode.SPATIAL -> "Filter only"
        UpscalerMode.TAAU -> "ResOwOlution TAA"
        UpscalerMode.FSR -> "AMD FSR"
        UpscalerMode.XESS -> "Intel XeSS"
        UpscalerMode.DLSS -> "NVIDIA DLSS"
    }

    private fun presetName(preset: QualityPreset): String = when (preset) {
        QualityPreset.CUSTOM -> "Custom"
        QualityPreset.NATIVE_AA -> "Native AA"
        QualityPreset.ULTRA_QUALITY -> "Ultra Quality"
        QualityPreset.QUALITY -> "Quality"
        QualityPreset.BALANCED -> "Balanced"
        QualityPreset.PERFORMANCE -> "Performance"
        QualityPreset.ULTRA_PERFORMANCE -> "Ultra Performance"
        QualityPreset.NATIVE -> "Full resolution"
    }
}
