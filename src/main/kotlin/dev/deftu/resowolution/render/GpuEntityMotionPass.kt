package dev.deftu.resowolution.render

//? if >=1.21.11 {
import com.mojang.blaze3d.buffers.Std140Builder
import com.mojang.blaze3d.buffers.Std140SizeCalculator
import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.systems.RenderSystem
import dev.deftu.resowolution.ResOwOlution
import dev.deftu.resowolution.render.EntityMotionPass.PACKED
import dev.deftu.resowolution.render.EntityMotionPass.VARIANTS
import dev.deftu.resowolution.render.EntityMotionPass.VARIANT_COLOR
import dev.deftu.resowolution.render.EntityMotionPass.VARIANT_MASK
import dev.deftu.resowolution.render.EntityMotionPass.scissorHeight
import dev.deftu.resowolution.render.EntityMotionPass.scissorWidth
import dev.deftu.resowolution.render.EntityMotionPass.scissorX
import dev.deftu.resowolution.render.EntityMotionPass.scissorY
import dev.deftu.resowolution.render.EntityMotionPass.writeInfo
import dev.deftu.resowolution.temporal.EntityMotionMath
import java.util.function.Supplier
import net.minecraft.client.renderer.MappableRingBuffer
import org.joml.Matrix4f

//? if >=26.4 {
/*import com.mojang.blaze3d.pipeline.RenderPipeline
*///?} else if >=26.3 {
import com.mojang.renderpearl.api.pipeline.RenderPipeline
//?} else {
/*import com.mojang.blaze3d.pipeline.RenderPipeline
*///?}

//? if >=26.3 {
import com.mojang.renderpearl.api.GpuFormat
import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.api.textures.FilterMode
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.api.textures.GpuTextureView
//?} else if >=26.2 {
/*import com.mojang.blaze3d.GpuFormat
import com.mojang.blaze3d.buffers.GpuBuffer
import com.mojang.blaze3d.textures.FilterMode
import com.mojang.blaze3d.textures.GpuTexture
import com.mojang.blaze3d.textures.GpuTextureView
*///?} else {
/*import com.mojang.blaze3d.buffers.GpuBuffer
import com.mojang.blaze3d.textures.FilterMode
import com.mojang.blaze3d.textures.GpuTexture
import com.mojang.blaze3d.textures.GpuTextureView
import com.mojang.blaze3d.textures.TextureFormat
*///?}

//? if =1.21.11 {
/*import dev.deftu.resowolution.temporal.vulkanmod.VulkanModTargets
*///?}

internal object GpuEntityMotionPass {
    private const val LABEL = "${ResOwOlution.NAME} entity motion"
    private const val USAGE = GpuTexture.USAGE_RENDER_ATTACHMENT or GpuTexture.USAGE_TEXTURE_BINDING

    private val label = Supplier { LABEL }
    private val samplerNames = Array(VARIANTS) { variant ->
        val names = ArrayList<String>(4)
        names += "DepthSampler"
        if (variant and VARIANT_MASK != 0) names += "PreEntityDepthSampler"
        if (variant and VARIANT_COLOR != 0) {
            names += "SceneColorSampler"
            names += "ReferenceColorSampler"
        }
        names.toTypedArray()
    }
    private val pipelines = arrayOfNulls<RenderPipeline>(VARIANTS)
    private val matrix = Matrix4f()
    private val infoSize = Std140SizeCalculator().putMat4f().putMat4f().putVec2().putVec2().putInt().putFloat().putInt().putInt().putVec4()
        .also { repeat(EntityMotionMath.MAX_RECORDS * 3) { _ -> it.putVec4() } }
        .get()
    private var info: MappableRingBuffer? = null
    private var texture: GpuTexture? = null
    private var textureView: GpuTextureView? = null
    private var preEntityView: GpuTextureView? = null
    private var referenceView: GpuTextureView? = null
    private var depthView: GpuTextureView? = null
    private var sceneColorView: GpuTextureView? = null
    private var std140: Std140Builder? = null

    internal val available: Boolean
        //? if =1.21.11 {
        /*get() = !VulkanModTargets.isLoaded
        *///?} else {
        get() = true
        //?}

    internal fun isBuilt(variant: Int): Boolean = pipelines[variant] != null

    internal fun build(variant: Int) {
        pipelines[variant] = pipeline(variant)
    }

    internal fun outputTexture(): TextureHandle = checkNotNull(texture)

    internal fun bindTarget(scaled: RenderTarget, variant: Int, preEntityDepth: OptionalTexture, referenceColor: OptionalTexture): Boolean {
        depthView = scaled.depthTextureView ?: return false
        if (variant and VARIANT_COLOR != 0) {
            sceneColorView = scaled.colorTextureView ?: return false
            referenceView = view(referenceView, checkNotNull(referenceColor))
        } else {
            sceneColorView = null
        }
        output(scaled.width, scaled.height)
        if (preEntityDepth != null && variant and VARIANT_MASK != 0) preEntityView = view(preEntityView, preEntityDepth) else closePreEntityView()
        return isPipelineReady(checkNotNull(pipelines[variant]))
    }

    internal fun uploadInfo(width: Int, height: Int, records: FloatArray, entities: Int, nameTags: Int, reactive: Int) {
        val buffer = info ?: MappableRingBuffer(label, GpuBuffer.USAGE_UNIFORM or GpuBuffer.USAGE_MAP_WRITE, infoSize).also { info = it }
        // Std140Builder is bound to one ByteBuffer and each map returns a new one, so it can't be cached.
        mapInfo(buffer) {
            std140 = Std140Builder.intoBuffer(it)
            writeInfo(width, height, records, entities, nameTags, reactive)
            std140 = null
        }
    }

    internal fun draw(variant: Int) {
        val buffer = checkNotNull(info)
        val depth = checkNotNull(depthView)
        val preEntity = preEntityView
        val sceneColor = sceneColorView
        val reference = referenceView
        withHalfFloatPass(label, checkNotNull(textureView)) { pass ->
            pass.bindPipeline(checkNotNull(pipelines[variant]))
            pass.enableScissor(scissorX(), scissorY(), scissorWidth(), scissorHeight())
            pass.bindSampler("DepthSampler", depth, FilterMode.NEAREST)
            if (preEntity != null) pass.bindSampler("PreEntityDepthSampler", preEntity, FilterMode.NEAREST)
            if (sceneColor != null && reference != null) {
                pass.bindSampler("SceneColorSampler", sceneColor, FilterMode.NEAREST)
                pass.bindSampler("ReferenceColorSampler", reference, FilterMode.NEAREST)
            }
            pass.setUniform("EntityMotionInfo", buffer.currentBuffer())
            pass.drawTriangle()
        }

        buffer.rotate()
        depthView = null
        sceneColorView = null
    }

    internal fun putMatrix(values: FloatArray) {
        checkNotNull(std140).putMat4f(matrix.set(values))
    }

    internal fun putVec2(x: Float, y: Float) {
        checkNotNull(std140).putVec2(x, y)
    }

    internal fun putInt(value: Int) {
        checkNotNull(std140).putInt(value)
    }

    internal fun putVec4(x: Float, y: Float, z: Float, w: Float) {
        checkNotNull(std140).putVec4(x, y, z, w)
    }

    internal fun putFloat(value: Float) {
        checkNotNull(std140).putFloat(value)
    }

    internal fun putRecords(records: FloatArray, drawn: Int) {
        val builder = checkNotNull(std140)
        for (i in 0 until drawn * 3) {
            val base = i * 4
            builder.putVec4(records[base], records[base + 1], records[base + 2], records[base + 3])
        }
    }

    internal fun releaseResources() {
        info?.close()
        info = null
        depthView = null
        sceneColorView = null
        closePreEntityView()
        referenceView?.close()
        referenceView = null
        textureView?.close()
        textureView = null
        texture?.close()
        texture = null
    }

    private fun output(width: Int, height: Int) {
        val existing = texture
        val view = textureView
        if (existing != null && view != null && !existing.isClosed && existing.getWidth(0) == width && existing.getHeight(0) == height) return
        view?.close()
        existing?.close()
        val device = RenderSystem.getDevice()
        //? if >=26.2 {
        val created = device.createTexture(LABEL, USAGE, GpuFormat.RGBA16_FLOAT, width, height, 1, 1)
        //?} else {
        /*val created = device.createTexture(LABEL, USAGE, TextureFormat.RGBA8, width, height, 1, 1)
        *///?}
        texture = created
        textureView = device.createTextureView(created)
    }

    private fun view(existing: GpuTextureView?, texture: GpuTexture): GpuTextureView {
        if (existing != null && !existing.isClosed && existing.texture() === texture) return existing
        existing?.close()
        return RenderSystem.getDevice().createTextureView(texture)
    }

    private fun closePreEntityView() {
        preEntityView?.close()
        preEntityView = null
    }

    private fun pipeline(variant: Int): RenderPipeline {
        val mask = variant and VARIANT_MASK != 0
        val color = variant and VARIANT_COLOR != 0
        val builder = RenderPipeline.builder()
            .withLocation(resourceId("pipeline/entity_motion" + (if (mask) "_mask" else "") + (if (color) "_color" else "")))
            .withFragmentShader(resourceId("core/entity_motion$SHADER_SUFFIX"))
            .withShaderDefine("ENTITY_MOTION_UNIFORM_BLOCK")
        if (mask) builder.withShaderDefine("ENTITY_MASK")
        if (color) builder.withShaderDefine("COLOR_REACTIVE")
        if (PACKED) {
            builder.withShaderDefine("PACKED_OUTPUT")
            builder.withShaderDefine(PackedMotion.DEFINE, PackedMotion.RANGE)
        }
        builder.withDepthRange()
        val samplers = samplerNames[variant]
        return builder.forScreenPass("EntityMotionInfo", *samplers).withHalfFloatOutput().build()
    }
}
//?}
