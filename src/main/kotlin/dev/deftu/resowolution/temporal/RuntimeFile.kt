package dev.deftu.resowolution.temporal

internal data class RuntimeFile(val name: String, val size: Long, val sha256: String, val required: Boolean = true)
