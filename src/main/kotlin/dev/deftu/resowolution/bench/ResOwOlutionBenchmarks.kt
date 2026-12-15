package dev.deftu.resowolution.bench

import dev.deftu.minebench.api.BenchmarkSuite
import dev.deftu.minebench.api.MineBenchEntrypoint
import dev.deftu.minebench.api.Scene
import dev.deftu.minebench.api.SuiteRegistry
import dev.deftu.minebench.api.Weather
import dev.deftu.resowolution.temporal.DlssAddon
import dev.deftu.resowolution.temporal.NativeBridge
import dev.deftu.resowolution.temporal.RuntimeDownloader
import dev.deftu.resowolution.temporal.TemporalUpscaler
import dev.deftu.resowolution.temporal.VulkanAccess

// The MineBench API is compile-only: reach classes that use it from this entrypoint and nowhere else.
object ResOwOlutionBenchmarks : MineBenchEntrypoint {
    //? if >=1.21 {
    private const val MOB = "minecraft:cow"
    private const val HAS_FABULOUS = true
    private val STRESS_BLOCKS = PistonClock.Blocks("minecraft:stone", "minecraft:sticky_piston", "minecraft:white_wool", "minecraft:air", "minecraft:redstone_block")
    //?} else {
    /*private const val MOB = "Cow"
    private const val HAS_FABULOUS = false
    private val STRESS_BLOCKS = PistonClock.Blocks("stone", "sticky_piston", "wool", "air", "redstone_block")
    *///?}

    private const val ENTITY_REFERENCE = "taa-tracking-off"

    override fun registerSuites(registry: SuiteRegistry) {
        registry.register(
            upscalerSuite(
                "resowolution",
                "ResOwOlution upscaling",
                "Every upscaler at Native AA, Quality and Performance on static terrain, next to the mod turned off.",
                BenchScene.STATIC,
            )
        )
        registry.register(
            upscalerSuite(
                "resowolution-flight",
                "ResOwOlution upscaling in flight",
                "Every upscaler at Native AA, Quality and Performance along the flight path, next to the mod turned off.",
                BenchScene.FLIGHT,
            )
        )

        val entities = BenchmarkSuite.builder("resowolution-entities", "Entity motion cost")
            .description("${MobParade.COUNT} cows moving in front of the camera, with Track moving entities on and off.")
        for (spec in BenchmarkCases.entityCases()) entities.addCase(UpscalerBenchCase(spec, scene(spec.scene).withHook(MobParade(MOB)), HAS_FABULOUS))
        registry.register(entities.reference(ENTITY_REFERENCE).build())

        val stress = BenchmarkSuite.builder("resowolution-stress", "Worst case for temporal upscaling")
            .description("Rain and a row of running pistons in view, with TAA, FSR, XeSS and DLSS at Quality next to the mod turned off.")
        for (spec in BenchmarkCases.stressCases()) {
            stress.addCase(UpscalerBenchCase(spec, scene(spec.scene).withWeather(Weather.RAIN).withHook(PistonClock(STRESS_BLOCKS)), HAS_FABULOUS))
        }
        registry.register(stress.reference(BenchmarkCases.OFF_ID).build())

        registry.addSystemInfo {
            BenchmarkCases.systemInfo(
                vulkan = VulkanAccess.isVulkan,
                nativeLoaded = NativeBridge.isLoaded,
                dlssAddon = DlssAddon.installed,
                runtimes = listOf(
                    runtime("fsr", NativeBridge.PROVIDER_FSR),
                    runtime("xess", NativeBridge.PROVIDER_XESS),
                    runtime("dlss", NativeBridge.PROVIDER_DLSS),
                ),
            )
        }
    }

    private fun upscalerSuite(id: String, name: String, description: String, scene: BenchScene): BenchmarkSuite {
        val suite = BenchmarkSuite.builder(id, name).description(description)
        for (spec in BenchmarkCases.upscalerCases(scene)) suite.addCase(UpscalerBenchCase(spec, scene(scene), HAS_FABULOUS))
        return suite.reference(BenchmarkCases.OFF_ID).build()
    }

    private fun runtime(id: String, provider: Int): RuntimeInfo =
        RuntimeInfo(id, RuntimeDownloader.state(provider), TemporalUpscaler.providerVersion(provider))

    private fun scene(scene: BenchScene): Scene = when (scene) {
        BenchScene.STATIC -> Scene.staticTerrain()
        BenchScene.FLIGHT -> Scene.flight()
    }
}
