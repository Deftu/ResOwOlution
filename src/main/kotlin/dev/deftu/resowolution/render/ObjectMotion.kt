package dev.deftu.resowolution.render

class ObjectMotion(val texture: TextureHandle, val packed: Boolean, val maskMode: Boolean) {
    /** minX, minY, maxX, maxY in texture coordinates. Outside it, [texture] is stale. */
    val rect = FloatArray(4)
}
