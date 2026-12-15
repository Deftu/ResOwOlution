package dev.deftu.resowolution.temporal

enum class VulkanBackendKind(val reversedDepth: Boolean, val upright: Boolean = false, val depthZeroToOne: Boolean = false) {
    VANILLA(reversedDepth = true, depthZeroToOne = true),
    POLYDIUM(reversedDepth = false),
    VULKANMOD(reversedDepth = false, upright = true, depthZeroToOne = true);

    val contextFlags: Int
        get() = NativeBridge.FLAG_AUTO_EXPOSURE or if (reversedDepth) NativeBridge.FLAG_DEPTH_INVERTED else 0

    fun adaptParams(params: FloatArray) {
        if (params[PARAM_FAR].isInfinite()) {
            params[PARAM_FAR] = Float.MAX_VALUE
        }

        if (!upright) return
        params[PARAM_JITTER_Y] = -params[PARAM_JITTER_Y]
        flipY(params, PARAM_VIEW_PROJ)
        flipY(params, PARAM_PREV_VIEW_PROJ)
    }

    fun taauJitterY(jitterY: Float): Float = if (upright) -jitterY else jitterY

    fun adaptTaauReprojection(reprojection: FloatArray, out: FloatArray) {
        reprojection.copyInto(out)
        if (!upright) return
        for (index in 0 until 16) {
            if ((index % 4 == 1) != (index / 4 == 1)) {
                out[index] = -out[index]
            }
        }
    }

    private fun flipY(matrix: FloatArray, offset: Int) {
        for (column in 0 until 4) {
            val index = offset + column * 4 + 1
            matrix[index] = -matrix[index]
        }
    }

    companion object {
        private const val PARAM_JITTER_Y = 1
        private const val PARAM_FAR = 5
        private const val PARAM_VIEW_PROJ = 7
        private const val PARAM_PREV_VIEW_PROJ = 23
    }
}
