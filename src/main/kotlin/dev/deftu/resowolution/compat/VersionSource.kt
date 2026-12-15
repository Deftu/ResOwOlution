package dev.deftu.resowolution.compat

internal class VersionSource(private var next: Int = -1) {
    fun next(): Int {
        val version = next
        next = if (version == Int.MIN_VALUE) -1 else version - 1
        return version
    }
}
