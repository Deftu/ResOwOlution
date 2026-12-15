//? if >=1.21.11 {
package dev.deftu.resowolution.render

import net.minecraft.client.gui.components.debug.DebugScreenDisplayer
import net.minecraft.client.gui.components.debug.DebugScreenEntry
import net.minecraft.resources.Identifier
import net.minecraft.world.level.Level
import net.minecraft.world.level.chunk.LevelChunk

//? if >=26.4 {
/*import net.minecraft.client.core.registries.ClientRegistries
import net.minecraft.client.gui.components.debug.DebugGroup
import net.minecraft.resources.ResourceKey
*///?}

object UpscalingDebugEntry : DebugScreenEntry {
    @JvmField
    val ID: Identifier = Identifier.fromNamespaceAndPath("resowolution", "upscaling")

    //? if >=26.4 {
    /*@JvmField
    val KEY: ResourceKey<DebugScreenEntry> = ResourceKey.create(ClientRegistries.DEBUG_SCREEN_ENTRY, ID)

    private val GROUP: DebugGroup = DebugGroup.Builder.titled(DebugInfo.TITLE).build()
    *///?}

    override fun display(displayer: DebugScreenDisplayer, level: Level?, clientChunk: LevelChunk?, serverChunk: LevelChunk?) {
        //? if >=26.4 {
        /*displayer.addToGroup(GROUP, DebugInfo.lines())
        *///?} else {
        displayer.addToGroup(ID, DebugInfo.titledLines())
        //?}
    }
}
//?}
