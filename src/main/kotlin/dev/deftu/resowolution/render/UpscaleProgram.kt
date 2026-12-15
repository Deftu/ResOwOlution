package dev.deftu.resowolution.render

data class UpscaleProgram(val location: String, val shader: String, val defines: List<Pair<String, Int>>) {
    companion object {
        fun of(pass: UpscalePass): UpscaleProgram {
            val filterSuffix = pass.filter?.let { "_$it" } ?: ""
            return UpscaleProgram("pipeline/${pass.name}$filterSuffix", "core/${pass.name}", listOfNotNull(pass.filter?.let { "FILTER" to it }))
        }

        fun writeUniforms(out: FloatArray, width: Int, height: Int, sharpness: Float) {
            out[0] = width.toFloat()
            out[1] = height.toFloat()
            out[2] = sharpness.coerceIn(0f, 1f)
        }
    }
}
