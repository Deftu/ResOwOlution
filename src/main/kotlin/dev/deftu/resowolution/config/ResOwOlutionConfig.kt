package dev.deftu.resowolution.config

import dev.deftu.resowolution.ResOwOlution
import dev.deftu.resowolution.gui.PreciseGuiScale
import dev.deftu.resowolution.gui.StatusReporter
import dev.deftu.resowolution.render.QualityPreset
import dev.deftu.resowolution.render.ScaleFilter
import dev.deftu.resowolution.render.TaauHistoryFilter
import dev.deftu.resowolution.temporal.DlssAddon
import dev.deftu.resowolution.temporal.DlssPreset
import dev.deftu.resowolution.temporal.FsrVersion
import dev.deftu.resowolution.temporal.NativeBridge
import dev.deftu.resowolution.temporal.RuntimeDownloader
import dev.deftu.resowolution.temporal.RuntimeState
import dev.deftu.resowolution.temporal.UpscalerMode
import org.polyfrost.oneconfig.api.config.v1.KtConfig
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Visualizer
import org.polyfrost.oneconfig.api.platform.v1.DesktopHelper
import java.net.URI

object ResOwOlutionConfig : KtConfig("${ResOwOlution.ID}.json", ResOwOlution.NAME, Category.QOL, "/assets/resowolution/resowolution.svg") {
    // OneConfig translates titles, descriptions, groups and dropdown entries that are translation keys
    // when it draws them, so everything shown here is a key.
    private const val RENDERING = "resowolution.config.category.rendering"
    private const val STATUS = "resowolution.config.subcategory.status"
    private const val SCALING = "resowolution.config.subcategory.render_scale"
    private const val UPSCALER = "resowolution.config.subcategory.upscaler"
    private const val IMAGE = "resowolution.config.subcategory.image"
    private const val DYNAMIC = "resowolution.config.subcategory.dynamic_resolution"
    private const val INTERFACE = "resowolution.config.category.interface"
    private const val GUI_SCALE = "resowolution.config.subcategory.gui_scale"
    private const val SUPPORT = "resowolution.config.category.support"

    var enabled by masterToggle()

    val statusCard by DummyProvider(null, null, RENDERING, STATUS, Visualizer.InfoVisualizer()) {
        description = StatusReporter.description
        addMetadata("type", StatusReporter.type)
    }

    var preset by dropdown(
        name = "resowolution.config.preset.title",
        defaultOption = QualityPreset.CUSTOM,
        options = QualityPreset.entries.toTypedArray(),
        description = "resowolution.config.preset.description",
        category = RENDERING,
        subcategory = SCALING,
        stringTransformer = { it.key },
    )

    var renderScale by slider(
        name = "resowolution.config.render_scale.title",
        def = 100f,
        description = "resowolution.config.render_scale.description",
        category = RENDERING,
        subcategory = SCALING,
        unit = "%",
        min = 25f,
        max = 200f,
        step = 5f,
    )

    var upscaler by dropdown(
        name = "resowolution.config.upscaler.title",
        defaultOption = UpscalerMode.TAAU,
        options = UpscalerMode.entries.toTypedArray(),
        description = "resowolution.config.upscaler.description",
        category = RENDERING,
        subcategory = UPSCALER,
        // OneConfig can't disable one dropdown entry, so DLSS is greyed out with a legacy colour code in its text.
        stringTransformer = { if (it == UpscalerMode.DLSS && !DlssAddon.installed) "resowolution.upscaler.dlss.addon_needed" else it.key },
    )

    val taaNote by info(
        name = UpscalerMode.TAAU.key,
        description = "resowolution.config.note.taa",
        category = RENDERING,
        subcategory = UPSCALER,
    )

    val fsrNote by vendorNote(UpscalerMode.FSR)
    val xessNote by vendorNote(UpscalerMode.XESS)
    val dlssNote by vendorNote(UpscalerMode.DLSS)

    val fsrDownload by downloadButton(UpscalerMode.FSR)
    val xessDownload by downloadButton(UpscalerMode.XESS)
    val dlssDownload by downloadButton(UpscalerMode.DLSS)

    val filterOnlyNote by info(
        name = UpscalerMode.SPATIAL.key,
        description = "resowolution.config.note.filter_only",
        category = RENDERING,
        subcategory = UPSCALER,
    )

    var fsrVersion by dropdown(
        name = "resowolution.config.fsr_version.title",
        defaultOption = FsrVersion.AUTO,
        options = FsrVersion.entries.toTypedArray(),
        description = "resowolution.config.fsr_version.description",
        category = RENDERING,
        subcategory = UPSCALER,
        stringTransformer = { if (!it.runsOn(RuntimeDownloader.fsrBuiltIn)) "resowolution.fsr_version.fsr_4.windows_only" else it.key },
    )

    var dlssPreset by dropdown(
        name = "resowolution.config.dlss_preset.title",
        defaultOption = DlssPreset.AUTO,
        options = DlssPreset.entries.toTypedArray(),
        description = "resowolution.config.dlss_preset.description",
        category = RENDERING,
        subcategory = UPSCALER,
        stringTransformer = { it.key },
    )

    var entityMotion by switch(
        name = "resowolution.config.entity_motion.title",
        def = true,
        description = "resowolution.config.entity_motion.description",
        category = RENDERING,
        subcategory = UPSCALER,
    )

    var textureDetailBoost by switch(
        name = "resowolution.config.texture_detail_boost.title",
        def = true,
        description = "resowolution.config.texture_detail_boost.description",
        category = RENDERING,
        subcategory = IMAGE,
    )

    var taauHistoryFilter by dropdown(
        name = "resowolution.config.taa_history_filter.title",
        defaultOption = TaauHistoryFilter.SHARP,
        options = TaauHistoryFilter.entries.toTypedArray(),
        description = "resowolution.config.taa_history_filter.description",
        category = RENDERING,
        subcategory = UPSCALER,
        stringTransformer = { it.key },
    )

    var filter by dropdown(
        name = "resowolution.config.filter.title",
        defaultOption = ScaleFilter.BILINEAR,
        options = ScaleFilter.entries.toTypedArray(),
        description = "resowolution.config.filter.description",
        category = RENDERING,
        subcategory = IMAGE,
        stringTransformer = { it.key },
    )

    var sharpness by slider(
        name = "resowolution.config.sharpness.title",
        def = 0f,
        description = "resowolution.config.sharpness.description",
        category = RENDERING,
        subcategory = IMAGE,
        unit = "%",
        min = 0f,
        max = 100f,
        step = 5f,
    )

    var dynamicResolution by switch(
        name = "resowolution.config.dynamic_resolution.title",
        def = false,
        description = "resowolution.config.dynamic_resolution.description",
        category = RENDERING,
        subcategory = DYNAMIC,
    )

    var targetFps by slider(
        name = "resowolution.config.target_fps.title",
        def = 60f,
        description = "resowolution.config.target_fps.description",
        category = RENDERING,
        subcategory = DYNAMIC,
        unit = " FPS",
        min = 30f,
        max = 360f,
        step = 5f,
    )

    var minScale by slider(
        name = "resowolution.config.min_scale.title",
        def = 50f,
        description = "resowolution.config.min_scale.description",
        category = RENDERING,
        subcategory = DYNAMIC,
        unit = "%",
        min = 25f,
        max = 100f,
        step = 5f,
    )

    var maxScale by slider(
        name = "resowolution.config.max_scale.title",
        def = 100f,
        description = "resowolution.config.max_scale.description",
        category = RENDERING,
        subcategory = DYNAMIC,
        unit = "%",
        min = 25f,
        max = 200f,
        step = 5f,
    )

    var preciseGuiScale by switch(
        name = "resowolution.config.precise_gui_scale.title",
        def = false,
        description = "resowolution.config.precise_gui_scale.description",
        category = INTERFACE,
        subcategory = GUI_SCALE,
    )

    var guiScale by slider(
        name = "resowolution.config.gui_scale.title",
        def = 2f,
        description = "resowolution.config.gui_scale.description",
        category = INTERFACE,
        subcategory = GUI_SCALE,
        min = 0.5f,
        max = 8f,
        step = 0.05f,
    )

    val openDiscord by button(
        name = "resowolution.config.discord.title",
        text = "resowolution.config.discord.button",
        description = "resowolution.config.discord.description",
        category = SUPPORT,
        subcategory = SUPPORT,
    ) { DesktopHelper.browse(URI("https://go.deftu.dev/discord")) }

    val reportBug by button(
        name = "resowolution.config.issues.title",
        text = "resowolution.config.issues.button",
        description = "resowolution.config.issues.description",
        category = SUPPORT,
        subcategory = SUPPORT,
    ) { DesktopHelper.browse(URI("https://github.com/Deftu/ResOwOlution/issues")) }

    val copyDebugInfo by button(
        name = "resowolution.config.debug_info.title",
        text = "resowolution.config.debug_info.button",
        description = "resowolution.config.debug_info.description",
        category = SUPPORT,
        subcategory = SUPPORT,
    ) { DebugInfo.copy() }

    val openKofi by button(
        name = "resowolution.config.kofi.title",
        text = "resowolution.config.kofi.button",
        description = "resowolution.config.kofi.description",
        category = SUPPORT,
        subcategory = SUPPORT,
    ) { DesktopHelper.browse(URI("https://go.deftu.dev/kofi")) }

    val moreMods by button(
        name = "resowolution.config.more_mods.title",
        text = "resowolution.config.more_mods.button",
        description = "resowolution.config.more_mods.description",
        category = SUPPORT,
        subcategory = SUPPORT,
    ) { DesktopHelper.browse(URI("https://go.deftu.dev/modrinth")) }

    var integratedGpuDefaultsApplied by Provider(false, null, null, null, null, Boolean::class.javaObjectType, Visualizer.SwitchVisualizer()) {
        addMetadata("hidden", true)
    }

    var approvedDownloads by Provider(0, null, null, null, null, Int::class.javaObjectType, Visualizer.SwitchVisualizer()) {
        addMetadata("hidden", true)
    }

    fun applyIntegratedGpuDefaults(integrated: Boolean) {
        if (integratedGpuDefaultsApplied) return
        integratedGpuDefaultsApplied = true
        if (integrated) taauHistoryFilter = TaauHistoryFilter.FAST
        refreshSnapshot()
        save()
    }

    @Transient
    var nativeCapture = false
        set(value) {
            if (field == value) return
            field = value
            refreshSnapshot()
        }

    @Volatile
    @JvmStatic
    var snapshot: ConfigSnapshot = buildSnapshot(0)
        private set

    fun refreshSnapshot() {
        snapshot = buildSnapshot(snapshot.revision + 1)
    }

    private fun buildSnapshot(revision: Int) = ConfigSnapshot(
        enabled = enabled,
        renderScale = if (nativeCapture) 100f else preset.scale ?: renderScale,
        nativeAa = !nativeCapture && preset.nativeAa,
        upscaler = if (nativeCapture) UpscalerMode.SPATIAL else upscaler,
        fsrVersion = fsrVersion.available(RuntimeDownloader.fsrBuiltIn),
        dlssPreset = dlssPreset,
        entityMotion = entityMotion,
        textureDetailBoost = textureDetailBoost,
        taauHistoryFilter = taauHistoryFilter,
        filter = filter,
        sharpness = if (nativeCapture) 0f else sharpness / 100f,
        dynamicResolution = !nativeCapture && dynamicResolution,
        targetFps = targetFps,
        minScale = minScale,
        maxScale = maxScale,
        preciseGuiScale = preciseGuiScale,
        guiScale = guiScale,
        approvedDownloads = approvedDownloads,
        revision = revision,
    )

    private fun vendorNote(mode: UpscalerMode) = info(
        name = mode.key,
        description = "resowolution.config.note.vendor",
        category = RENDERING,
        subcategory = UPSCALER,
    )

    private fun downloadButton(mode: UpscalerMode) = button(
        name = "resowolution.config.download.${mode.name.lowercase()}.title",
        description = "resowolution.config.download.${mode.name.lowercase()}.description",
        category = RENDERING,
        subcategory = UPSCALER,
        textKey = "resowolution.config.download.button",
    ) {
        val provider = mode.provider ?: return@button
        approvedDownloads = approvedDownloads or NativeBridge.providerBit(provider)
        save()
        refreshSnapshot()
        refreshHidden()
    }

    private fun downloadHidden(mode: UpscalerMode): Boolean {
        val provider = mode.provider ?: return true
        return upscaler != mode ||
            snapshot.downloadApproved(provider) ||
            !RuntimeDownloader.downloadsSupported ||
            RuntimeDownloader.isBuiltIn(provider) ||
            (mode == UpscalerMode.DLSS && !DlssAddon.installed) ||
            RuntimeDownloader.state(provider) == RuntimeState.READY
    }

    init {
        StatusReporter.register()
        hideIf(::taaNote) { upscaler != UpscalerMode.TAAU }
        hideIf(::fsrNote) { upscaler != UpscalerMode.FSR }
        hideIf(::xessNote) { upscaler != UpscalerMode.XESS }
        hideIf(::dlssNote) { upscaler != UpscalerMode.DLSS }
        hideIf(::fsrDownload) { downloadHidden(UpscalerMode.FSR) }
        hideIf(::xessDownload) { downloadHidden(UpscalerMode.XESS) }
        hideIf(::dlssDownload) { downloadHidden(UpscalerMode.DLSS) }
        hideIf(::filterOnlyNote) { upscaler != UpscalerMode.SPATIAL }
        hideIf(::guiScale) { !preciseGuiScale }
        hideIf(::fsrVersion) { upscaler != UpscalerMode.FSR }
        hideIf(::dlssPreset) { upscaler != UpscalerMode.DLSS }
        hideIf(::taauHistoryFilter) { upscaler != UpscalerMode.TAAU }
        addCallback(::upscaler) { refreshHidden(); false }
        hideIf(::targetFps) { !dynamicResolution }
        hideIf(::minScale) { !dynamicResolution }
        hideIf(::maxScale) { !dynamicResolution }
        addCallback(::dynamicResolution) { refreshHidden(); false }
        // OneConfig doesn't re-read a property changed by another property's callback, so the preset
        // can't write its scale into the slider.
        hideIf(::renderScale) { preset != QualityPreset.CUSTOM }
        addCallback(::preset) { refreshHidden(); false }
        addCallback(::preciseGuiScale) { refreshHidden(); PreciseGuiScale.refresh(); false }
        addCallback(::guiScale) { PreciseGuiScale.refresh(); false }
        addCallback(::enabled) { PreciseGuiScale.refresh(); false }
        for (option in arrayOf(::enabled, ::preset, ::renderScale, ::upscaler, ::fsrVersion, ::dlssPreset, ::entityMotion, ::textureDetailBoost, ::taauHistoryFilter, ::filter, ::sharpness, ::dynamicResolution, ::targetFps, ::minScale, ::maxScale, ::preciseGuiScale, ::guiScale)) {
            addCallback(option) { refreshSnapshot(); false }
        }
    }

    fun refreshHidden() {
        tree?.map?.values?.forEach { (it as? Property<*>)?.revaluateDisplay() }
    }
}
