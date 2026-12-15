package dev.deftu.resowolution.render

object DualOutput {
    // Both outputs carry the same color, so either order works.
    fun locationsUsable(fragColor: Int, screenColor: Int): Boolean =
        (fragColor == 0 && screenColor == 1) || (fragColor == 1 && screenColor == 0)
}
