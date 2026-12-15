package dev.deftu.resowolution.render

data class UpscalePass(val name: String, val linearSampling: Boolean, val filter: Int? = null) {
    val slot: Int = when (name) {
        "fsr_easu" -> 0
        "fsr_rcas" -> 1
        "nis" -> 2
        else -> 3 + (filter ?: 0) * 2 + (if (linearSampling) 1 else 0)
    }

    companion object {
        val SLOTS = 3 + ScaleFilter.entries.size * 2

        val FSR_EASU = UpscalePass("fsr_easu", linearSampling = true)
        val FSR_RCAS = UpscalePass("fsr_rcas", linearSampling = false)
        val NIS = UpscalePass("nis", linearSampling = true)

        fun upscale(filter: Int, linearSampling: Boolean) = UpscalePass("upscale", linearSampling, filter)
    }
}
