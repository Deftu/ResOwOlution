package dev.deftu.resowolution.bench

import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

object StressLayout {
    fun origin(cameraX: Double, cameraY: Double, cameraZ: Double, yaw: Float, pitch: Float, distance: Double, out: IntArray) {
        val yawRad = Math.toRadians(yaw.toDouble())
        val pitchRad = Math.toRadians(pitch.toDouble())
        out[0] = floor(cameraX - sin(yawRad) * cos(pitchRad) * distance).toInt()
        out[1] = floor(cameraY - sin(pitchRad) * distance).toInt()
        out[2] = floor(cameraZ + cos(yawRad) * cos(pitchRad) * distance).toInt()
    }
}
