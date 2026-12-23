package dev.deftu.resowolution.render

import dev.deftu.resowolution.temporal.TemporalStatus
import dev.deftu.resowolution.temporal.UpscalerMode
import dev.deftu.resowolution.util.Translations

object ScalingStatus {
    private fun needsVulkan(facts: StatusFacts, name: String, instead: String): String {
        val addon = facts.upscaler == UpscalerMode.DLSS && !facts.dlssAddonInstalled
        val key = when {
            facts.vulkanSupported && addon -> "resowolution.status.needs_vulkan.switch_addon"
            facts.vulkanSupported -> "resowolution.status.needs_vulkan.switch"
            facts.polydiumVulkan && addon -> "resowolution.status.needs_vulkan.polydium_addon"
            facts.polydiumVulkan -> "resowolution.status.needs_vulkan.polydium"
            addon -> "resowolution.status.needs_vulkan.version_addon"
            else -> "resowolution.status.needs_vulkan.version"
        }

        return Translations.get(key, name, instead, UpscalerMode.TAAU.displayName)
    }

    const val TAA_STALL_TICKS = 40

    fun describe(facts: StatusFacts): StatusReport {
        if (!facts.enabled) return idle("resowolution.status.off.heading", "resowolution.status.off")
        if (!facts.inWorld) return idle("resowolution.status.no_world.heading", "resowolution.status.no_world")
        if (!facts.canScale) {
            return blocked(
                Blocker.NO_FRAMEBUFFERS,
                Translations.get("resowolution.status.no_framebuffers.heading"),
                Translations.get("resowolution.status.no_framebuffers"),
            )
        }

        return when (facts.upscaler) {
            UpscalerMode.SPATIAL -> if (facts.scale == 1f) notScaling() else working(facts, Translations.get("resowolution.status.filter_name", facts.filterName))
            UpscalerMode.TAAU -> describeTaa(facts)
            else -> describeVendor(facts)
        }
    }

    private fun describeTaa(facts: StatusFacts): StatusReport {
        val name = UpscalerMode.TAAU.displayName
        if (facts.temporal == TemporalStatus.PACK_TAA) return packTaa(facts, name)
        if (facts.taaActive) return working(facts, name)
        if (facts.scale == 1f && !facts.nativeAa) return notScaling()
        if (facts.anaglyph) {
            return blocked(
                Blocker.TAA_3D,
                Translations.get("resowolution.status.cant_run", name),
                Translations.get("resowolution.status.taa_3d", name, fallback(facts)),
            )
        }

        if (facts.taaIdleTicks < TAA_STALL_TICKS) {
            return StatusReport(
                Translations.get("resowolution.status.starting", name),
                Translations.get("resowolution.status.taa_starting"),
                StatusKind.WAITING,
                null,
            )
        }

        return StatusReport(
            Translations.get("resowolution.status.stopped", name),
            Translations.get("resowolution.status.taa_stopped", name, fallback(facts)),
            StatusKind.FAILED,
            Blocker.TAA_FAILED,
        )
    }

    private fun describeVendor(facts: StatusFacts): StatusReport {
        val name = facts.upscaler.displayName
        val instead = fallback(facts)
        val cantRun = Translations.get("resowolution.status.cant_run", name)
        return when (facts.temporal) {
            TemporalStatus.ACTIVE -> working(facts, name)

            TemporalStatus.OFF -> StatusReport(
                Translations.get("resowolution.status.starting", name),
                Translations.get("resowolution.status.checking", fallback(facts, untilThen = true)),
                StatusKind.WAITING,
                null,
            )

            TemporalStatus.UNSCALED -> StatusReport(
                Translations.get("resowolution.status.not_scaling.heading"),
                Translations.get("resowolution.status.vendor_unscaled", name),
                StatusKind.IDLE,
                null,
            )

            TemporalStatus.DOWNLOAD_NOT_APPROVED -> blocked(
                Blocker.DOWNLOAD_NOT_APPROVED,
                Translations.get("resowolution.status.download_not_approved.heading", name),
                Translations.get("resowolution.status.download_not_approved", name, vendor(facts.upscaler), fallback(facts, untilThen = true)),
            )

            TemporalStatus.DOWNLOAD_NEEDED, TemporalStatus.DOWNLOADING -> StatusReport(
                Translations.get("resowolution.status.downloading.heading", name),
                Translations.get("resowolution.status.downloading", vendor(facts.upscaler), fallback(facts, untilThen = true)),
                StatusKind.WAITING,
                null,
            )

            TemporalStatus.NEEDS_VULKAN -> blocked(Blocker.NEEDS_VULKAN, cantRun, needsVulkan(facts, name, instead))

            TemporalStatus.UNSUPPORTED -> blocked(
                Blocker.UNSUPPORTED,
                cantRun,
                Translations.get("resowolution.status.unsupported", name, instead, UpscalerMode.TAAU.displayName),
            )

            TemporalStatus.ADDON_NEEDED -> blocked(Blocker.ADDON_NEEDED, cantRun, Translations.get("resowolution.status.addon_needed", name, instead))

            TemporalStatus.DOWNLOAD_FAILED -> blocked(
                Blocker.DOWNLOAD_FAILED,
                Translations.get("resowolution.status.download_failed.heading", name),
                Translations.get("resowolution.status.download_failed", name, instead),
            )

            TemporalStatus.RESTART_NEEDED -> blocked(
                Blocker.RESTART_NEEDED,
                Translations.get("resowolution.status.restart_needed.heading"),
                Translations.get("resowolution.status.restart_needed", name, fallback(facts, untilThen = true)),
            )

            TemporalStatus.PACK_TAA -> packTaa(facts, name)

            TemporalStatus.FAILED -> StatusReport(
                Translations.get("resowolution.status.stopped", name),
                Translations.get("resowolution.status.vendor_stopped", name, instead),
                StatusKind.FAILED,
                Blocker.UPSCALER_FAILED,
            )
        }
    }

    private fun packTaa(facts: StatusFacts, name: String) = blocked(
        Blocker.PACK_TAA,
        Translations.get("resowolution.status.pack_taa.heading", name),
        Translations.get("resowolution.status.pack_taa", name, fallback(facts)),
    )

    private fun working(facts: StatusFacts, upscaler: String): StatusReport {
        val output = "${facts.outputWidth}x${facts.outputHeight}"
        val body = if (facts.scale == 1f) {
            if (facts.dynamic) {
                Translations.get("resowolution.status.working.full_dynamic", output, upscaler, facts.minScale, facts.maxScale, facts.targetFps)
            } else {
                Translations.get("resowolution.status.working.full", output, upscaler)
            }
        } else {
            val render = "${facts.renderWidth}x${facts.renderHeight}"
            val percent = Math.round(facts.scale * 100)
            if (facts.dynamic) {
                val key = if (facts.scale < 1f) "resowolution.status.working.down_dynamic" else "resowolution.status.working.up_dynamic"
                Translations.get(key, render, percent, upscaler, output, facts.minScale, facts.maxScale, facts.targetFps)
            } else {
                val key = if (facts.scale < 1f) "resowolution.status.working.down" else "resowolution.status.working.up"
                Translations.get(key, render, percent, upscaler, output)
            }
        }

        return StatusReport(Translations.get("resowolution.status.working.heading"), body, StatusKind.WORKING, null)
    }

    private fun notScaling() = StatusReport(
        Translations.get("resowolution.status.not_scaling.heading"),
        Translations.get("resowolution.status.not_scaling"),
        StatusKind.IDLE,
        null,
    )

    private fun idle(headingKey: String, bodyKey: String) =
        StatusReport(Translations.get(headingKey), Translations.get(bodyKey), StatusKind.IDLE, null)

    private fun blocked(blocker: Blocker, heading: String, body: String) = StatusReport(heading, body, StatusKind.BLOCKED, blocker)

    private fun fallback(facts: StatusFacts, untilThen: Boolean = false): String = when {
        facts.scale == 1f -> Translations.get("resowolution.status.fallback.unscaled")
        untilThen -> Translations.get("resowolution.status.fallback.filter_until", facts.filterName)
        else -> Translations.get("resowolution.status.fallback.filter", facts.filterName)
    }

    private fun vendor(mode: UpscalerMode): String = when (mode) {
        UpscalerMode.FSR -> Translations.get("resowolution.status.vendor.amd")
        UpscalerMode.XESS -> Translations.get("resowolution.status.vendor.intel")
        UpscalerMode.DLSS -> Translations.get("resowolution.status.vendor.nvidia")
        else -> Translations.get("resowolution.status.vendor.other")
    }
}
