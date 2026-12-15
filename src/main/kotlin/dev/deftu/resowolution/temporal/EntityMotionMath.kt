package dev.deftu.resowolution.temporal

import kotlin.math.abs

object EntityMotionMath {
    const val RECORD_FLOATS = 12
    const val MAX_RECORDS = 64
    const val MAX_RECORDS_LEGACY = 32

    private val source = DoubleArray(16)

    fun pistonOffset(progress: Float, extending: Boolean): Float {
        val clamped = progress.coerceIn(0f, 1f)
        return if (extending) clamped - 1f else 1f - clamped
    }
    private val inverse = DoubleArray(16)

    fun invert(m: FloatArray, out: FloatArray): Boolean {
        if (!invert(m, inverse)) return false
        for (i in 0 until 16) out[i] = inverse[i].toFloat()
        return true
    }

    fun invert(m: FloatArray, out: DoubleArray): Boolean {
        val a = source
        for (i in 0 until 16) a[i] = m[i].toDouble()
        out[0] = a[5] * a[10] * a[15] - a[5] * a[11] * a[14] - a[9] * a[6] * a[15] + a[9] * a[7] * a[14] + a[13] * a[6] * a[11] - a[13] * a[7] * a[10]
        out[4] = -a[4] * a[10] * a[15] + a[4] * a[11] * a[14] + a[8] * a[6] * a[15] - a[8] * a[7] * a[14] - a[12] * a[6] * a[11] + a[12] * a[7] * a[10]
        out[8] = a[4] * a[9] * a[15] - a[4] * a[11] * a[13] - a[8] * a[5] * a[15] + a[8] * a[7] * a[13] + a[12] * a[5] * a[11] - a[12] * a[7] * a[9]
        out[12] = -a[4] * a[9] * a[14] + a[4] * a[10] * a[13] + a[8] * a[5] * a[14] - a[8] * a[6] * a[13] - a[12] * a[5] * a[10] + a[12] * a[6] * a[9]
        out[1] = -a[1] * a[10] * a[15] + a[1] * a[11] * a[14] + a[9] * a[2] * a[15] - a[9] * a[3] * a[14] - a[13] * a[2] * a[11] + a[13] * a[3] * a[10]
        out[5] = a[0] * a[10] * a[15] - a[0] * a[11] * a[14] - a[8] * a[2] * a[15] + a[8] * a[3] * a[14] + a[12] * a[2] * a[11] - a[12] * a[3] * a[10]
        out[9] = -a[0] * a[9] * a[15] + a[0] * a[11] * a[13] + a[8] * a[1] * a[15] - a[8] * a[3] * a[13] - a[12] * a[1] * a[11] + a[12] * a[3] * a[9]
        out[13] = a[0] * a[9] * a[14] - a[0] * a[10] * a[13] - a[8] * a[1] * a[14] + a[8] * a[2] * a[13] + a[12] * a[1] * a[10] - a[12] * a[2] * a[9]
        out[2] = a[1] * a[6] * a[15] - a[1] * a[7] * a[14] - a[5] * a[2] * a[15] + a[5] * a[3] * a[14] + a[13] * a[2] * a[7] - a[13] * a[3] * a[6]
        out[6] = -a[0] * a[6] * a[15] + a[0] * a[7] * a[14] + a[4] * a[2] * a[15] - a[4] * a[3] * a[14] - a[12] * a[2] * a[7] + a[12] * a[3] * a[6]
        out[10] = a[0] * a[5] * a[15] - a[0] * a[7] * a[13] - a[4] * a[1] * a[15] + a[4] * a[3] * a[13] + a[12] * a[1] * a[7] - a[12] * a[3] * a[5]
        out[14] = -a[0] * a[5] * a[14] + a[0] * a[6] * a[13] + a[4] * a[1] * a[14] - a[4] * a[2] * a[13] - a[12] * a[1] * a[6] + a[12] * a[2] * a[5]
        out[3] = -a[1] * a[6] * a[11] + a[1] * a[7] * a[10] + a[5] * a[2] * a[11] - a[5] * a[3] * a[10] - a[9] * a[2] * a[7] + a[9] * a[3] * a[6]
        out[7] = a[0] * a[6] * a[11] - a[0] * a[7] * a[10] - a[4] * a[2] * a[11] + a[4] * a[3] * a[10] + a[8] * a[2] * a[7] - a[8] * a[3] * a[6]
        out[11] = -a[0] * a[5] * a[11] + a[0] * a[7] * a[9] + a[4] * a[1] * a[11] - a[4] * a[3] * a[9] - a[8] * a[1] * a[7] + a[8] * a[3] * a[5]
        out[15] = a[0] * a[5] * a[10] - a[0] * a[6] * a[9] - a[4] * a[1] * a[10] + a[4] * a[2] * a[9] + a[8] * a[1] * a[6] - a[8] * a[2] * a[5]

        val determinant = a[0] * out[0] + a[1] * out[4] + a[2] * out[8] + a[3] * out[12]
        if (abs(determinant) < 1e-30) return false
        val scale = 1.0 / determinant
        for (i in 0 until 16) out[i] *= scale
        return true
    }

    // False when a record reaches behind the camera; only the whole target is safe then.
    fun screenRect(records: FloatArray, boxes: Int, tags: Int, viewProj: FloatArray, width: Int, height: Int, margin: Float, out: FloatArray): Boolean {
        bounds[0] = Float.POSITIVE_INFINITY
        bounds[1] = Float.POSITIVE_INFINITY
        bounds[2] = Float.NEGATIVE_INFINITY
        bounds[3] = Float.NEGATIVE_INFINITY
        for (i in 0 until boxes) {
            val base = i * RECORD_FLOATS
            for (corner in 0 until 8) {
                val x = records[base + if (corner and 1 == 0) 0 else 4]
                val y = records[base + if (corner and 2 == 0) 1 else 5]
                val z = records[base + if (corner and 4 == 0) 2 else 6]
                if (!include(viewProj, x, y, z)) return false
            }
        }

        for (i in boxes until boxes + tags) {
            val base = i * RECORD_FLOATS
            for (corner in 0 until 4) {
                val s = if (corner and 1 == 0) 0f else 1f
                val r = if (corner and 2 == 0) 0f else 1f
                val x = records[base] + records[base + 4] * s + records[base + 8] * r
                val y = records[base + 1] + records[base + 5] * s + records[base + 9] * r
                val z = records[base + 2] + records[base + 6] * s + records[base + 10] * r
                if (!include(viewProj, x, y, z)) return false
            }
        }

        out[0] = ((bounds[0] * 0.5f + 0.5f) * width - margin).coerceIn(0f, width.toFloat())
        out[1] = ((bounds[1] * 0.5f + 0.5f) * height - margin).coerceIn(0f, height.toFloat())
        out[2] = ((bounds[2] * 0.5f + 0.5f) * width + margin).coerceIn(0f, width.toFloat())
        out[3] = ((bounds[3] * 0.5f + 0.5f) * height + margin).coerceIn(0f, height.toFloat())
        return true
    }

    private val bounds = FloatArray(4)

    fun covers(outer: FloatArray, inner: FloatArray): Boolean =
        inner[0] >= inner[2] || inner[1] >= inner[3] ||
            (inner[0] >= outer[0] && inner[1] >= outer[1] && inner[2] <= outer[2] && inner[3] <= outer[3])

    private fun include(m: FloatArray, x: Float, y: Float, z: Float): Boolean {
        val w = m[3] * x + m[7] * y + m[11] * z + m[15]
        if (w <= MIN_CLIP_W) return false
        val ndcX = (m[0] * x + m[4] * y + m[8] * z + m[12]) / w
        val ndcY = (m[1] * x + m[5] * y + m[9] * z + m[13]) / w
        if (ndcX < bounds[0]) bounds[0] = ndcX
        if (ndcY < bounds[1]) bounds[1] = ndcY
        if (ndcX > bounds[2]) bounds[2] = ndcX
        if (ndcY > bounds[3]) bounds[3] = ndcY
        return true
    }

    private const val MIN_CLIP_W = 1e-4f

    fun multiply(a: FloatArray, b: FloatArray, out: FloatArray) {
        for (column in 0 until 4) {
            for (row in 0 until 4) {
                var sum = 0f
                for (k in 0 until 4) {
                    sum += a[k * 4 + row] * b[column * 4 + k]
                }

                out[column * 4 + row] = sum
            }
        }
    }
}
