package dev.deftu.resowolution.bench

import dev.deftu.resowolution.config.ResOwOlutionConfig
import dev.deftu.resowolution.render.QualityPreset
import dev.deftu.resowolution.temporal.UpscalerMode

internal class SavedSettings(
    private val enabled: Boolean,
    private val upscaler: UpscalerMode,
    private val preset: QualityPreset,
    private val dynamicResolution: Boolean,
    private val entityMotion: Boolean,
) {
    fun restore() {
        val config = ResOwOlutionConfig
        config.enabled = enabled
        config.upscaler = upscaler
        config.preset = preset
        config.dynamicResolution = dynamicResolution
        config.entityMotion = entityMotion
        config.refreshSnapshot()
    }

    companion object {
        fun capture(): SavedSettings {
            val config = ResOwOlutionConfig
            return SavedSettings(config.enabled, config.upscaler, config.preset, config.dynamicResolution, config.entityMotion)
        }
    }
}
