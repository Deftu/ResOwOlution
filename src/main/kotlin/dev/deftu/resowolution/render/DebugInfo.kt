package dev.deftu.resowolution.render

import dev.deftu.resowolution.config.ResOwOlutionConfig
import dev.deftu.resowolution.temporal.TemporalUpscaler
import dev.deftu.resowolution.util.Translations

object DebugInfo {
    const val TITLE = "ResOwOlution"

    private var cache: Cached? = null
    private var titledSource: List<String>? = null
    private var titled: List<String> = emptyList()

    @JvmStatic
    fun lines(): List<String> {
        val main = RenderTargets.mainRenderTarget()
        val config = ResOwOlutionConfig.snapshot
        val scale = WorldScaler.scale(config)
        val upscaler = TemporalUpscaler.debugName() ?: TaauUpscaler.debugName()
        val note = TemporalUpscaler.debugNote()
        val timings = TemporalUpscaler.debugTimings() ?: TaauUpscaler.debugTimings()
        val motionCount = entityMotionCount()
        val masked = WorldScaler.objectMotion?.maskMode == true
        val filterName = config.filter.displayName
        val dynamicLine = WorldScaler.dynamicResolutionDebugLine()
        val language = Translations.language()
        val cached = cache
        if (cached != null && cached.matches(scale, main.width, main.height, filterName, config.sharpness, config.dynamicResolution, config.enabled, upscaler, note, motionCount, masked, timings, dynamicLine, language)) {
            return cached.lines
        }

        val lines = format(
            scale,
            WorldScaler.scaled(main.width, scale),
            WorldScaler.scaled(main.height, scale),
            main.width,
            main.height,
            filterName,
            config.sharpness,
            config.dynamicResolution,
            config.enabled,
            upscaler,
            note,
            motionCount,
            masked,
            timings,
            dynamicLine,
        )

        cache = Cached(scale, main.width, main.height, filterName, config.sharpness, config.dynamicResolution, config.enabled, upscaler, note, motionCount, masked, timings, dynamicLine, language, lines)
        return lines
    }

    @JvmStatic
    fun titledLines(): List<String> {
        val lines = lines()
        if (lines !== titledSource) {
            titledSource = lines
            titled = listOf(TITLE) + lines
        }

        return titled
    }

    private fun entityMotionCount(): Int = if (WorldScaler.objectMotion != null) EntityMotion.count else 0

    private fun format(
        scale: Float,
        renderWidth: Int,
        renderHeight: Int,
        outputWidth: Int,
        outputHeight: Int,
        filterName: String,
        sharpness: Float,
        dynamic: Boolean,
        enabled: Boolean,
        upscaler: String?,
        upscalerNote: String?,
        entityMotionCount: Int = 0,
        entityMotionMasked: Boolean = false,
        upscalerTimings: String? = null,
        dynamicLine: String? = null,
    ): List<String> {
        if (!enabled) return listOf(Translations.get("resowolution.debug.off"))
        val lines = ArrayList<String>(6)
        val renderKey = if (dynamic) "resowolution.debug.render_dynamic" else "resowolution.debug.render"
        lines += Translations.get(renderKey, Math.round(scale * 100), "${renderWidth}x$renderHeight", "${outputWidth}x$outputHeight")
        if (dynamicLine != null) lines += dynamicLine

        if (upscaler != null && upscalerNote == null) {
            lines += Translations.get("resowolution.debug.upscaler", upscaler)
        } else {
            lines += Translations.get("resowolution.debug.filter", filterName)
            if (upscaler != null) lines += Translations.get("resowolution.debug.upscaler_note", upscaler, upscalerNote)
        }

        val sharpening = Math.round(sharpness * 100)
        if (sharpening > 0) lines += Translations.get("resowolution.debug.sharpening", sharpening)
        if (entityMotionCount > 0) {
            val motionKey = if (entityMotionMasked) "resowolution.debug.entity_motion_masked" else "resowolution.debug.entity_motion_boxes"
            lines += Translations.get(motionKey, entityMotionCount)
        }

        if (upscalerTimings != null) lines += upscalerTimings
        return lines
    }

    // Holds every input of one rendered set of lines.
    @Suppress("LongParameterList")
    private class Cached(
        private val scale: Float,
        private val outputWidth: Int,
        private val outputHeight: Int,
        private val filterName: String,
        private val sharpness: Float,
        private val dynamic: Boolean,
        private val enabled: Boolean,
        private val upscaler: String?,
        private val note: String?,
        private val motionCount: Int,
        private val masked: Boolean,
        private val timings: String?,
        private val dynamicLine: String?,
        private val language: Any?,
        val lines: List<String>,
    ) {
        // Identity is enough for the cached strings and the language, and it skips comparing their contents every frame.
        @Suppress("LongParameterList", "AvoidReferentialEquality")
        fun matches(
            scale: Float,
            outputWidth: Int,
            outputHeight: Int,
            filterName: String,
            sharpness: Float,
            dynamic: Boolean,
            enabled: Boolean,
            upscaler: String?,
            note: String?,
            motionCount: Int,
            masked: Boolean,
            timings: String?,
            dynamicLine: String?,
            language: Any?,
        ): Boolean = scale == this.scale &&
            outputWidth == this.outputWidth &&
            outputHeight == this.outputHeight &&
            sharpness == this.sharpness &&
            dynamic == this.dynamic &&
            enabled == this.enabled &&
            motionCount == this.motionCount &&
            masked == this.masked &&
            filterName == this.filterName &&
            upscaler == this.upscaler &&
            note == this.note &&
            timings === this.timings &&
            dynamicLine === this.dynamicLine &&
            language === this.language
    }
}
