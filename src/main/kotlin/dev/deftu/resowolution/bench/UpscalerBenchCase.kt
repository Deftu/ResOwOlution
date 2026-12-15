package dev.deftu.resowolution.bench

import dev.deftu.minebench.api.Availability
import dev.deftu.minebench.api.BenchmarkCase
import dev.deftu.minebench.api.CaseContext
import dev.deftu.minebench.api.CaseSettings
import dev.deftu.minebench.api.CaseTiming
import dev.deftu.minebench.api.GraphicsLevel
import dev.deftu.minebench.api.Metric
import dev.deftu.minebench.api.MetricDirection
import dev.deftu.minebench.api.MetricKind
import dev.deftu.minebench.api.MetricSpec
import dev.deftu.minebench.api.Scene
import dev.deftu.resowolution.config.ResOwOlutionConfig
import dev.deftu.resowolution.render.QualityPreset
import dev.deftu.resowolution.render.RenderTargets
import dev.deftu.resowolution.render.TaauUpscaler
import dev.deftu.resowolution.render.WorldScaler
import dev.deftu.resowolution.temporal.TemporalStatus
import dev.deftu.resowolution.temporal.TemporalUpscaler
import dev.deftu.resowolution.temporal.UpscalerMode
import dev.deftu.resowolution.temporal.VulkanAccess

internal class UpscalerBenchCase(
    private val spec: CaseSpec,
    override val scene: Scene,
    private val hasFabulous: Boolean,
) : BenchmarkCase {
    override val id: String = spec.id
    override val name: String = spec.name

    private val mode = spec.upscaler
    private val temporal = mode != null && mode != UpscalerMode.SPATIAL
    private val taa = mode == UpscalerMode.TAAU

    override val timing: CaseTiming = if (temporal) TEMPORAL_TIMING else CaseTiming.DEFAULT
    override val settings: CaseSettings = if (spec.graphics == BenchGraphics.FABULOUS) FABULOUS_SETTINGS else FANCY_SETTINGS
    override val requiredMods: Set<String> = BenchmarkCases.requiredMods(spec)

    private var saved: SavedSettings? = null
    private var width: Metric? = null
    private var height: Metric? = null
    private var gpu: Metric? = null
    private var timingsRevision = 0

    override fun availability(): Availability {
        BenchmarkCases.fixedReason(spec, hasFabulous)?.let { return Availability.unavailable(it) }
        val provider = mode?.provider ?: return Availability.available()
        val status = TemporalUpscaler.probeStatus(provider)
        val reason = BenchmarkCases.unavailableReason(status, TemporalUpscaler.probeDetail(provider, status))
        return if (reason == null) Availability.available() else Availability.unavailable(reason)
    }

    override fun setup(context: CaseContext) {
        BenchmarkCases.suiteWarning(spec, VulkanAccess.isVulkan, context.repeat)?.let(context::warn)
        if (saved == null) saved = SavedSettings.capture()
        apply()
        width = context.metric(RENDER_WIDTH)
        height = context.metric(RENDER_HEIGHT)
        gpu = if (temporal) context.metric(UPSCALER_GPU) else null
        timingsRevision = currentTimingsRevision()
    }

    override fun isReady(context: CaseContext): Boolean {
        val main = RenderTargets.mainRenderTarget()
        val status = TemporalUpscaler.status
        val readiness = BenchmarkCases.readiness(
            mode,
            status,
            TaauUpscaler.isActive,
            if (taa) TaauUpscaler.renderWidth else TemporalUpscaler.renderWidth,
            if (taa) TaauUpscaler.renderHeight else TemporalUpscaler.renderHeight,
            WorldScaler.scaled(main.width),
            WorldScaler.scaled(main.height),
        )
        if (readiness == Readiness.FAILED) context.fail(failureReason(status))
        return readiness == Readiness.READY
    }

    override fun onFrame(context: CaseContext) {
        val status = TemporalUpscaler.status
        if (BenchmarkCases.stopReason(mode, status, TaauUpscaler.isActive) != null) {
            context.fail(failureReason(status))
            return
        }

        if (!temporal) {
            val main = RenderTargets.mainRenderTarget()
            width?.record(WorldScaler.scaled(main.width).toDouble())
            height?.record(WorldScaler.scaled(main.height).toDouble())
            return
        }

        width?.record((if (taa) TaauUpscaler.renderWidth else TemporalUpscaler.renderWidth).toDouble())
        height?.record((if (taa) TaauUpscaler.renderHeight else TemporalUpscaler.renderHeight).toDouble())
        val millis = if (taa) TaauUpscaler.gpuMillis() else TemporalUpscaler.gpuMillis().toDouble()
        val revision = currentTimingsRevision()
        if (revision != timingsRevision) {
            timingsRevision = revision
            if (millis >= 0.0) gpu?.record(millis)
        }
    }

    override fun cleanup(context: CaseContext) {
        saved?.restore()
        saved = null
    }

    private fun failureReason(status: TemporalStatus): String {
        if (status == TemporalStatus.PACK_TAA) BenchmarkCases.unavailableReason(status)?.let { return it }
        val provider = mode?.provider
        if (provider != null && (status == TemporalStatus.FAILED || status == TemporalStatus.DOWNLOAD_FAILED)) {
            BenchmarkCases.unavailableReason(status, TemporalUpscaler.probeDetail(provider, status))?.let { return it }
        }

        return BenchmarkCases.stopReason(mode, status, false) ?: BenchmarkCases.UPSCALER_STOPPED
    }

    private fun currentTimingsRevision(): Int = if (taa) TaauUpscaler.timingsRevision else TemporalUpscaler.timingsRevision

    private fun apply() {
        val config = ResOwOlutionConfig
        if (mode == null) {
            config.enabled = false
        } else {
            config.enabled = true
            config.upscaler = mode
            config.preset = spec.preset ?: QualityPreset.CUSTOM
            config.dynamicResolution = false
            spec.entityMotion?.let { config.entityMotion = it }
        }

        config.refreshSnapshot()
    }

    private companion object {
        const val RENDER_DISTANCE = 12
        val FANCY_SETTINGS: CaseSettings = CaseSettings.builder().renderDistance(RENDER_DISTANCE).graphics(GraphicsLevel.FANCY).build()
        val FABULOUS_SETTINGS: CaseSettings = CaseSettings.builder().renderDistance(RENDER_DISTANCE).graphics(GraphicsLevel.FABULOUS).build()

        // XeSS compiles its kernels on first context creation, which can take many seconds.
        val TEMPORAL_TIMING: CaseTiming = CaseTiming.builder().readyTimeoutSeconds(60.0).settleSeconds(2.0).build()

        val RENDER_WIDTH: MetricSpec = MetricSpec.builder("resowolution.render_width", "Render width")
            .unit("px").kind(MetricKind.PER_RUN).decimals(0).build()
        val RENDER_HEIGHT: MetricSpec = MetricSpec.builder("resowolution.render_height", "Render height")
            .unit("px").kind(MetricKind.PER_RUN).decimals(0).build()
        val UPSCALER_GPU: MetricSpec = MetricSpec.builder("resowolution.upscaler_gpu_ms", "Upscaler GPU time")
            .unit("ms").kind(MetricKind.PER_FRAME).direction(MetricDirection.LOWER_IS_BETTER).decimals(2).build()
    }
}
