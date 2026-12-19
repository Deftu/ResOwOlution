package dev.deftu.resowolution

import dev.deftu.resowolution.config.ResOwOlutionConfig
import dev.deftu.resowolution.gui.PreciseGuiScale
import dev.deftu.resowolution.render.CompareView
import dev.deftu.resowolution.temporal.TemporalRuntime
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.loader.api.FabricLoader
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.polyfrost.compose.host.ComposeHost
import org.polyfrost.compose.host.GuiScaleProvider

object ResOwOlution : ClientModInitializer {
    const val NAME = "ResOwOlution"
    const val ID = "resowolution"

    val VERSION: String = FabricLoader.getInstance().getModContainer(ID).orElseThrow().metadata.version.friendlyString

    @JvmField
    val LOGGER: Logger = LogManager.getLogger(NAME)

    override fun onInitializeClient() {
        ResOwOlutionConfig.preload()
        ResOwOlutionConfig.refreshSnapshot()
        TemporalRuntime.preload()
        CompareView.init()
        ComposeHost.overrideGuiScale(GuiScaleProvider { if (PreciseGuiScale.active) PreciseGuiScale.scale else 0f })
    }
}
