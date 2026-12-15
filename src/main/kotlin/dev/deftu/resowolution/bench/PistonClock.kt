package dev.deftu.resowolution.bench

import dev.deftu.minebench.api.SceneContext
import dev.deftu.minebench.api.SceneHook

internal class PistonClock(private val blocks: Blocks) : SceneHook {
    class Blocks(val stone: String, val stickyPiston: String, val pushed: String, val air: String, val redstoneBlock: String)

    private val powerOn = arrayOfNulls<String>(PISTONS)
    private val powerOff = arrayOfNulls<String>(PISTONS)
    private val origin = IntArray(3)
    private var ticks = 0
    private var powered = false

    override fun setup(scene: SceneContext) {
        StressLayout.origin(scene.cameraX, scene.cameraY, scene.cameraZ, scene.cameraYaw, scene.cameraPitch, DISTANCE, origin)
        val y = origin[1]
        val z = origin[2]
        for (i in 0 until PISTONS) {
            val x = origin[0] + (i - PISTONS / 2) * SPACING
            // A default-state sticky piston faces north, so the pushed block ends at z - 2.
            for (dz in -2..1) scene.setBlock(x, y - 1, z + dz, blocks.stone)
            scene.setBlock(x, y, z - 2, blocks.air)
            scene.setBlock(x, y, z - 1, blocks.pushed)
            scene.setBlock(x, y, z, blocks.stickyPiston)
            scene.setBlock(x, y, z + 1, blocks.air)
            powerOn[i] = "setblock $x $y ${z + 1} ${blocks.redstoneBlock}"
            powerOff[i] = "setblock $x $y ${z + 1} ${blocks.air}"
        }

        ticks = 0
        powered = false
    }

    override fun tick(scene: SceneContext) {
        if (++ticks < HALF_PERIOD_TICKS) return
        ticks = 0
        powered = !powered
        val commands = if (powered) powerOn else powerOff
        for (command in commands) scene.runCommand(command ?: continue)
    }

    private companion object {
        const val PISTONS = 5
        const val SPACING = 2
        const val DISTANCE = 10.0
        const val HALF_PERIOD_TICKS = 6
    }
}
