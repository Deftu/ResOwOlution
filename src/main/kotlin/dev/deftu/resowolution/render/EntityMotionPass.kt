package dev.deftu.resowolution.render

//? if >=1.21 {
import com.mojang.blaze3d.pipeline.RenderTarget
//?} else {
/*import net.minecraft.client.render.pipeline.RenderTarget
*///?}
import dev.deftu.resowolution.ResOwOlution
import dev.deftu.resowolution.temporal.EntityMotionMath
import dev.deftu.resowolution.temporal.TemporalFrame
import kotlin.math.ceil

//? if >=1.21.11 {
private typealias EntityMotionBackend = GpuEntityMotionPass
//?} else {
/*private typealias EntityMotionBackend = GlEntityMotionPass
*///?}

object EntityMotionPass {
    //? if >=1.21.11 && <26.2 {
    /*internal const val PACKED = true
    *///?} else {
    internal const val PACKED = false
    //?}

    //? if >=1.21.11 {
    internal const val MAX_DRAWN = EntityMotionMath.MAX_RECORDS
    private const val BUILD_ERROR = "Couldn't build the entity motion pipeline"
    //?} else {
    /*internal const val MAX_DRAWN = EntityMotionMath.MAX_RECORDS_LEGACY
    private const val BUILD_ERROR = "Couldn't compile the entity motion shader"
    *///?}

    internal const val VARIANT_MASK = 1
    internal const val VARIANT_COLOR = 2
    internal const val VARIANTS = 4

    // Covers sub-pixel jitter and rounding at the record edges.
    private const val RECT_MARGIN = 2f

    internal val failed = BooleanArray(VARIANTS)
    private val invViewProj = FloatArray(16)
    private val rect = FloatArray(4)
    private var result: ObjectMotion? = null

    internal fun render(
        scaled: RenderTarget,
        preEntityDepth: OptionalTexture,
        records: FloatArray,
        entities: Int,
        nameTags: Int,
        maskMode: Boolean,
        colorReactive: Boolean,
    ): ObjectMotion? {
        val reactive = EntityMotion.uploadedReactive
        val referenceColor = if (colorReactive) OpaqueDepth.referenceColor else NO_TEXTURE
        if ((entities + nameTags + reactive <= 0 && referenceColor == NO_TEXTURE) || !TemporalFrame.recorded) return null
        if (maskMode && preEntityDepth == NO_TEXTURE) return null
        if (!EntityMotionBackend.available()) return null
        val width = scaled.width
        val height = scaled.height
        if (referenceColor != NO_TEXTURE ||
            !EntityMotionMath.screenRect(records, entities + reactive, nameTags, TemporalFrame.viewProj, width, height, RECT_MARGIN, rect)
        ) {
            rect[0] = 0f
            rect[1] = 0f
            rect[2] = width.toFloat()
            rect[3] = height.toFloat()
        }
        if (rect[0] >= rect[2] || rect[1] >= rect[3]) return null
        val variant = (if (maskMode) VARIANT_MASK else 0) or (if (referenceColor != NO_TEXTURE) VARIANT_COLOR else 0)
        if (!prepare(variant)) return null
        if (!EntityMotionMath.invert(TemporalFrame.viewProj, invViewProj)) return null
        if (!EntityMotionBackend.bindTarget(scaled, variant, preEntityDepth, referenceColor)) return null
        EntityMotionBackend.uploadInfo(width, height, records, entities, nameTags, reactive)
        EntityMotionBackend.draw(variant)

        val target = EntityMotionBackend.outputTexture()
        val existing = result
        val motion = if (existing != null && existing.texture == target && existing.maskMode == maskMode) existing else ObjectMotion(target, PACKED, maskMode).also { result = it }
        rect.copyInto(motion.rect)
        return motion
    }

    fun release() {
        EntityMotionBackend.releaseResources()
        result = null
    }

    // Texture and framebuffer rows run the same way on both backends, so the rect needs no Y flip.
    internal fun scissorX(): Int = rect[0].toInt()
    internal fun scissorY(): Int = rect[1].toInt()
    internal fun scissorWidth(): Int = ceil(rect[2]).toInt() - scissorX()
    internal fun scissorHeight(): Int = ceil(rect[3]).toInt() - scissorY()

    private fun prepare(variant: Int): Boolean {
        if (EntityMotionBackend.isBuilt(variant)) return true
        if (failed[variant]) return false
        runCatching { EntityMotionBackend.build(variant) }.onFailure {
            failed[variant] = true
            ResOwOlution.LOGGER.error(BUILD_ERROR, it)
        }

        return !failed[variant]
    }

    // Field order must match infoSize and UNIFORM_NAMES.
    internal fun writeInfo(width: Int, height: Int, records: FloatArray, entities: Int, nameTags: Int, reactive: Int) {
        val jitter = TemporalFrame.jitterPixels
        EntityMotionBackend.putMatrix(invViewProj)
        EntityMotionBackend.putMatrix(TemporalFrame.prevViewProj)
        EntityMotionBackend.putVec2(width.toFloat(), height.toFloat())
        EntityMotionBackend.putVec2(jitter.x, jitter.y)
        EntityMotionBackend.putInt(entities)
        EntityMotionBackend.putFloat(1f)
        EntityMotionBackend.putInt(nameTags)
        EntityMotionBackend.putInt(reactive)
        EntityMotionBackend.putVec4(rect[0], rect[1], rect[2], rect[3])
        EntityMotionBackend.putRecords(records, entities + reactive + nameTags)
    }
}
