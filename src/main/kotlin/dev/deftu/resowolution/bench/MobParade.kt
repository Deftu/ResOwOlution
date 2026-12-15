package dev.deftu.resowolution.bench

import dev.deftu.minebench.api.EntityHandle
import dev.deftu.minebench.api.SceneContext
import dev.deftu.minebench.api.SceneHook
import kotlin.math.cos
import kotlin.math.sin

internal class MobParade(private val type: String) : SceneHook {
    private val handles = arrayOfNulls<EntityHandle>(COUNT)
    private val baseX = DoubleArray(COUNT)
    private val baseY = DoubleArray(COUNT)
    private val baseZ = DoubleArray(COUNT)
    private var rightX = 0.0
    private var rightZ = 0.0
    private var facing = 0f

    override fun setup(scene: SceneContext) {
        val yaw = Math.toRadians(scene.cameraYaw.toDouble())
        val pitch = Math.toRadians(scene.cameraPitch.toDouble())
        val forwardX = -sin(yaw) * cos(pitch)
        val forwardY = -sin(pitch)
        val forwardZ = cos(yaw) * cos(pitch)
        rightX = -cos(yaw)
        rightZ = -sin(yaw)
        facing = scene.cameraYaw + 180f

        for (i in 0 until COUNT) {
            val distance = NEAREST + (i / COLUMNS) * ROW_SPACING
            val side = (i % COLUMNS - (COLUMNS - 1) / 2.0) * distance * SPREAD
            val x = scene.cameraX + forwardX * distance + rightX * side
            val y = scene.cameraY + forwardY * distance - EYE_HEIGHT
            val z = scene.cameraZ + forwardZ * distance + rightZ * side
            baseX[i] = x
            baseY[i] = y
            baseZ[i] = z
            handles[i] = scene.spawnEntity(type, x, y, z, facing)
        }
    }

    override fun tick(scene: SceneContext) {
        val time = scene.elapsedSeconds * SWAY_SPEED
        for (i in 0 until COUNT) {
            val handle = handles[i] ?: continue
            if (!handle.isAlive) continue
            val offset = SWAY * sin(time + i * PHASE_STEP)
            handle.moveTo(baseX[i] + rightX * offset, baseY[i], baseZ[i] + rightZ * offset, facing)
        }
    }

    companion object {
        const val COUNT = 100
        private const val COLUMNS = 10
        private const val NEAREST = 6.0
        private const val ROW_SPACING = 2.0
        private const val SPREAD = 0.1
        private const val EYE_HEIGHT = 1.0
        private const val SWAY = 1.5
        private const val SWAY_SPEED = 3.0
        private const val PHASE_STEP = 0.7
    }
}
