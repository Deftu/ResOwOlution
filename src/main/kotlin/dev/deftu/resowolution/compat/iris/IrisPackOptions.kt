package dev.deftu.resowolution.compat.iris

import dev.deftu.resowolution.compat.PackTaaState

object IrisPackOptions {
    private const val OFF = "0"

    private val taaOptions = listOf(
        "TAA",
        "TAA_DEFINE",
        "AA_TYPE",
        "ANTI_ALIASING",
        "EFFECT_TAA_ENABLED",
        "taaEnabled",
        "TAA_ENABLED",
        "TAAU",
        "TAA_UPSCALING",
    )

    private val taaFallbackOptions = listOf("TAA_MODE")

    private val taaJitterOptions = listOf("TAA_JITTER")

    private val motionBlurOptions = mapOf(
        "MOTION_BLUR" to OFF,
        "MOTION_BLURRING" to OFF,
        "MOTION_BLUR_EFFECT" to "-1",
    )

    fun resolve(options: PackOptionSet, values: Map<String, String>, sources: PackSources, wanted: Boolean): PackOverrides {
        if (wanted) {
            if (sources.supportsMacro) return force(options, values, emptyMap(), PackTaaState.NO_TAA)

            val jitterOff = offValues(options, taaJitterOptions)
            val taaPrograms = if (jitterOff.isEmpty()) emptySet() else sources.taaPrograms()
            if (taaPrograms.isNotEmpty()) return force(options, values, jitterOff, PackTaaState.FORCED_OFF, taaPrograms)
        }

        val taa = offValues(options, taaOptions).ifEmpty { offValues(options, taaFallbackOptions) }
        val state = when {
            !options.hasTaaLookingOption() -> PackTaaState.NO_TAA
            wanted && taa.isNotEmpty() -> PackTaaState.FORCED_OFF
            else -> PackTaaState.PACK_TAA
        }

        if (!wanted || state == PackTaaState.PACK_TAA) {
            return PackOverrides(values, state, wanted, emptyMap())
        }

        return force(options, values, taa, state)
    }

    private fun force(
        options: PackOptionSet,
        values: Map<String, String>,
        taa: Map<String, String>,
        state: PackTaaState,
        skippedPrograms: Set<String> = emptySet(),
    ): PackOverrides {
        val forced = taa + motionBlurOptions.mapNotNull { (name, value) -> options.offValue(name, value)?.let { name to it } }
        return PackOverrides(
            values = values + forced,
            state = state,
            wanted = true,
            userValues = forced.keys.associateWith { values[it] },
            skippedPrograms = skippedPrograms,
        )
    }

    private fun offValues(options: PackOptionSet, names: List<String>): Map<String, String> =
        names.mapNotNull { name -> options.offValue(name, OFF)?.let { name to it } }.toMap()
}
