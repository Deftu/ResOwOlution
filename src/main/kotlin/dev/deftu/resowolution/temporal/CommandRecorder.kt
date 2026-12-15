package dev.deftu.resowolution.temporal

// Not (Long) -> Unit: that boxes the handle on every per-frame call.
fun interface CommandRecorder {
    fun record(commandBuffer: Long)
}
