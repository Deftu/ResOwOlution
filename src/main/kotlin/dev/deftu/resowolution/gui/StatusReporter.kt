package dev.deftu.resowolution.gui

import androidx.compose.runtime.mutableStateOf
import dev.deftu.resowolution.ResOwOlution
import dev.deftu.resowolution.config.ResOwOlutionConfig
import dev.deftu.resowolution.render.NoticeGate
import dev.deftu.resowolution.render.RenderTargets
import dev.deftu.resowolution.render.ScalingStatus
import dev.deftu.resowolution.render.StatusFacts
import dev.deftu.resowolution.render.StatusKind
import dev.deftu.resowolution.render.StatusReport
import dev.deftu.resowolution.render.TaauUpscaler
import dev.deftu.resowolution.temporal.DlssAddon
import dev.deftu.resowolution.render.WorldScaler
import dev.deftu.resowolution.temporal.TemporalStatus
import dev.deftu.resowolution.temporal.TemporalUpscaler
import dev.deftu.resowolution.temporal.UpscalerMode
import dev.deftu.resowolution.util.Translations
import net.minecraft.client.Minecraft
import org.polyfrost.oneconfig.api.event.v1.eventHandler
import org.polyfrost.oneconfig.api.event.v1.events.TickEvent
import org.polyfrost.oneconfig.api.notifications.v1.NotificationType
import org.polyfrost.oneconfig.api.notifications.v1.Notifications

//? if >=26.2 {
private const val VULKAN_SUPPORTED = true
//?} else {
/*private const val VULKAN_SUPPORTED = false
*///?}

//? if >=1.21 && <1.21.11 {
/*private const val POLYDIUM_VULKAN = false
*///?} else {
private const val POLYDIUM_VULKAN = true
//?}

object StatusReporter {
    // OneConfig's info card reads description and type through toString() while composing; Compose state
    // makes it recompose when the text changes. The first tick fills it in, once a language is loaded.
    private val report = mutableStateOf(StatusReport("", "", StatusKind.IDLE, null))

    val description: Any = object {
        override fun toString(): String = report.value.text
    }

    val type: Any = object {
        override fun toString(): String = report.value.kind.infoType
    }

    private val notices = NoticeGate(settleTicks = 20)
    private var registered = false
    private var taaIdleTicks = 0

    private var lastRevision = -1
    private var lastInWorld = false
    private var lastCanScale = true
    private var lastScale = Float.NaN
    private var lastWidth = -1
    private var lastHeight = -1
    private var lastTemporal: TemporalStatus? = null
    private var lastTaaActive = false
    private var lastTaaStalled = false
    private var lastAnaglyph = false
    private var lastLanguage: Any? = null

    fun register() {
        if (registered) return
        registered = true
        eventHandler { _: TickEvent.End -> tick() }
    }

    // Every input is compared on its own, so an unchanged tick allocates nothing.
    @Suppress("ComplexCondition")
    private fun tick() {
        val config = ResOwOlutionConfig.snapshot
        val inWorld = inWorld()
        val taaActive = TaauUpscaler.isActive
        taaIdleTicks = if (config.enabled && inWorld && config.upscaler == UpscalerMode.TAAU && !taaActive) {
            minOf(taaIdleTicks + 1, ScalingStatus.TAA_STALL_TICKS)
        } else {
            0
        }

        val taaStalled = taaIdleTicks >= ScalingStatus.TAA_STALL_TICKS
        val canScale = RenderTargets.canScale
        val scale = WorldScaler.scale
        val main = RenderTargets.mainRenderTarget()
        val width = main.width
        val height = main.height
        val temporal = TemporalUpscaler.status
        val anaglyph = anaglyph
        val language = Translations.language()
        if (config.revision != lastRevision || inWorld != lastInWorld || canScale != lastCanScale || scale != lastScale ||
            width != lastWidth || height != lastHeight || temporal != lastTemporal || taaActive != lastTaaActive ||
            taaStalled != lastTaaStalled || anaglyph != lastAnaglyph || language !== lastLanguage
        ) {
            lastRevision = config.revision
            lastInWorld = inWorld
            lastCanScale = canScale
            lastScale = scale
            lastWidth = width
            lastHeight = height
            if (temporal != lastTemporal) ResOwOlutionConfig.refreshHidden()
            lastTemporal = temporal
            lastTaaActive = taaActive
            lastTaaStalled = taaStalled
            lastAnaglyph = anaglyph
            lastLanguage = language
            report.value = ScalingStatus.describe(
                StatusFacts(
                    enabled = config.enabled,
                    inWorld = inWorld,
                    canScale = canScale,
                    scale = scale,
                    renderWidth = WorldScaler.scaled(width, scale),
                    renderHeight = WorldScaler.scaled(height, scale),
                    outputWidth = width,
                    outputHeight = height,
                    upscaler = config.upscaler,
                    filterName = config.filter.displayName,
                    nativeAa = config.nativeAa,
                    temporal = temporal,
                    taaActive = taaActive,
                    taaIdleTicks = taaIdleTicks,
                    anaglyph = anaglyph,
                    dynamic = config.dynamicResolution,
                    minScale = Math.round(config.minScale),
                    maxScale = Math.round(config.maxScale),
                    targetFps = Math.round(config.targetFps),
                    vulkanSupported = VULKAN_SUPPORTED,
                    polydiumVulkan = POLYDIUM_VULKAN,
                    dlssAddonInstalled = DlssAddon.installed,
                ),
            )
        }

        val current = report.value
        val blocker = current.blocker
        val key = if (blocker == null) NoticeGate.NONE else blocker.ordinal * UpscalerMode.entries.size + config.upscaler.ordinal
        if (notices.update(key)) {
            val type = if (current.kind == StatusKind.FAILED) NotificationType.ERROR else NotificationType.WARNING
            Notifications.send(ResOwOlution.NAME, current.body, type)
        }
    }

    private fun inWorld(): Boolean = Minecraft.getInstance().level != null

    //? if >=1.21 {
    private val anaglyph: Boolean
        get() = false
    //?} else {
    /*private val anaglyph: Boolean
        get() = Minecraft.getInstance().options.anaglyph
    *///?}
}
