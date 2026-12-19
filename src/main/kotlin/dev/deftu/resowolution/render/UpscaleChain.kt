package dev.deftu.resowolution.render

//? if >=1.21 {
import com.mojang.blaze3d.pipeline.RenderTarget
//?} else {
/*import com.mojang.blaze3d.pipeline.RenderTarget
*///?}

object UpscaleChain {
    private val FILTERS = ScaleFilter.values()
    private val PLAIN = Array(FILTERS.size) { FILTERS[it].passes }
    private val SHARPENED = Array(FILTERS.size) { withRcas(PLAIN[it]) }
    private val LEGACY_PLAIN = Array(FILTERS.size) { PLAIN[legacyFilter(FILTERS[it]).ordinal] }
    private val LEGACY_SHARPENED = Array(FILTERS.size) { SHARPENED[legacyFilter(FILTERS[it]).ordinal] }

    fun build(filter: ScaleFilter, sharpness: Float, isLegacyGl121: Boolean): List<UpscalePass> {
        val sharpen = sharpness > 0f
        return when {
            isLegacyGl121 -> if (sharpen) LEGACY_SHARPENED[filter.ordinal] else LEGACY_PLAIN[filter.ordinal]
            sharpen -> SHARPENED[filter.ordinal]
            else -> PLAIN[filter.ordinal]
        }
    }

    fun writesDestination(passCount: Int, index: Int): Boolean = (passCount - 1 - index) % 2 == 0

    private fun legacyFilter(filter: ScaleFilter): ScaleFilter = when (filter) {
        ScaleFilter.FSR, ScaleFilter.NIS -> ScaleFilter.BILINEAR
        else -> filter
    }

    private fun withRcas(passes: List<UpscalePass>): List<UpscalePass> =
        if (passes.last() == UpscalePass.FSR_RCAS) passes else passes + UpscalePass.FSR_RCAS
}

internal inline fun ScratchTarget.runChain(source: RenderTarget, destination: RenderTarget, count: Int, drawPass: (input: RenderTarget, output: RenderTarget, index: Int) -> Unit) {
    val intermediate = if (count > 1) get(destination.width, destination.height) else {
        release()
        null
    }

    var input = source
    for (index in 0 until count) {
        val output = if (UpscaleChain.writesDestination(count, index)) destination else checkNotNull(intermediate)
        drawPass(input, output, index)
        input = output
    }
}
