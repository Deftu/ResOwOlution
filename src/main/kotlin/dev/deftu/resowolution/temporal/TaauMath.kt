package dev.deftu.resowolution.temporal

object TaauMath {
    private val inverse = DoubleArray(16)

    fun jitterNdc(jitterPixels: Float, renderSize: Int): Float = 2f * jitterPixels / renderSize.toFloat()

    fun removeJitter(projection: FloatArray, ndcX: Float, ndcY: Float) {
        for (column in 0 until 4) {
            val base = column * 4
            projection[base] -= ndcX * projection[base + 3]
            projection[base + 1] -= ndcY * projection[base + 3]
        }
    }

    fun reprojection(viewProj: FloatArray, prevViewProj: FloatArray, out: FloatArray): Boolean {
        if (!EntityMotionMath.invert(viewProj, inverse)) return false
        for (column in 0 until 4) {
            for (row in 0 until 4) {
                var sum = 0.0
                for (k in 0 until 4) {
                    sum += prevViewProj[k * 4 + row] * inverse[column * 4 + k]
                }

                out[column * 4 + row] = sum.toFloat()
            }
        }

        return true
    }
}
