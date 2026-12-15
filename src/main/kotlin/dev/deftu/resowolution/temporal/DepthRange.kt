package dev.deftu.resowolution.temporal

object DepthRange {
    // Vanilla builds its projection from the device's answer, so that wins when available.
    fun isZeroToOne(deviceZeroToOne: Boolean?, kind: VulkanBackendKind?): Boolean = deviceZeroToOne ?: (kind?.depthZeroToOne == true)

    fun glToZeroToOne(matrix: FloatArray, offset: Int) {
        for (column in 0 until 4) {
            val base = offset + column * 4
            matrix[base + 2] = 0.5f * (matrix[base + 2] + matrix[base + 3])
        }
    }
}
