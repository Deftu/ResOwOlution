package dev.deftu.resowolution.render

//? if >=1.21.11 {
import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.systems.RenderSystem
import dev.deftu.resowolution.ResOwOlution
import org.joml.Matrix4f

//? if >=26.4 {
/*import com.mojang.blaze3d.pipeline.RenderPipeline
*///?} else if >=26.3 {
import com.mojang.renderpearl.api.pipeline.RenderPipeline
//?} else {
/*import com.mojang.blaze3d.pipeline.RenderPipeline
*///?}

//? if >=26.3 {
import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.api.commands.RenderPass
import com.mojang.renderpearl.api.textures.FilterMode
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.api.textures.GpuTextureView
//?} else {
/*import com.mojang.blaze3d.buffers.GpuBuffer
import com.mojang.blaze3d.systems.RenderPass
import com.mojang.blaze3d.textures.FilterMode
import com.mojang.blaze3d.textures.GpuTexture
import com.mojang.blaze3d.textures.GpuTextureView
*///?}

import com.mojang.blaze3d.buffers.Std140Builder
import com.mojang.blaze3d.buffers.Std140SizeCalculator
import net.minecraft.client.renderer.MappableRingBuffer
import java.util.function.Supplier

object GpuUpscaler {
    private const val TAAU_LABEL = "${ResOwOlution.NAME} temporal upscale"

    private const val LABEL = "${ResOwOlution.NAME} upscale"

    private val upscaleLabel = Supplier { LABEL }
    private val taauLabel = Supplier { TAAU_LABEL }

    private val pipelines = arrayOfNulls<RenderPipeline>(UpscalePass.SLOTS)
    private val scratch = ScratchTarget()
    private val uniforms = FloatArray(3)
    private val upscaleInfoSize = Std140SizeCalculator().putVec2().putFloat().get()
    private var upscaleInfo: MappableRingBuffer? = null
    private val taauPipelines = TaauVariantSelector(TaauPipelines, TaauFallback.DROP_DUAL)
    private val reprojectionMatrix = Matrix4f()
    private val taauInfoSize = Std140SizeCalculator().putMat4f().putVec2().putVec2().putVec2().putFloat().putVec4().get()
    private var taauInfo: MappableRingBuffer? = null
    private val maskViews = arrayOfNulls<GpuTextureView>(5)
    private val NO_MOTION_RECT = FloatArray(4)

    var screenWritten = false
        private set

    fun draw(source: RenderTarget, destination: RenderTarget, passes: List<UpscalePass>, sharpness: Float) {
        val width = destination.width
        val height = destination.height
        UpscaleProgram.writeUniforms(uniforms, width, height, sharpness)
        val info = upscaleInfo ?: MappableRingBuffer(upscaleLabel, GpuBuffer.USAGE_UNIFORM or GpuBuffer.USAGE_MAP_WRITE, upscaleInfoSize).also { upscaleInfo = it }
        mapInfo(info) { Std140Builder.intoBuffer(it).putVec2(uniforms[0], uniforms[1]).putFloat(uniforms[2]) }

        val count = passes.size
        val infoBuffer = info.currentBuffer()
        scratch.runChain(source, destination, count) { input, output, index ->
            val pass = passes[index]
            val pipeline = pipelines[pass.slot] ?: build(pass).also { pipelines[pass.slot] = it }
            drawPass(input, output, pipeline, infoBuffer, if (pass.linearSampling) FilterMode.LINEAR else FilterMode.NEAREST)
        }
        info.rotate()
    }

    fun release() {
        scratch.release()
        upscaleInfo?.close()
        upscaleInfo = null
    }

    private val compareLabel = Supplier { "${ResOwOlution.NAME} compare" }
    private var compareInfo: MappableRingBuffer? = null

    fun drawSplit(left: RenderTarget?, right: RenderTarget?, destination: RenderTarget, split: Int) {
        val destinationView = destination.colorTextureView ?: return
        val width = destination.width
        val height = destination.height
        val pass = CompareView.STRETCH
        val pipeline = pipelines[pass.slot] ?: build(pass).also { pipelines[pass.slot] = it }
        UpscaleProgram.writeUniforms(uniforms, width, height, 0f)
        val info = compareInfo ?: MappableRingBuffer(compareLabel, GpuBuffer.USAGE_UNIFORM or GpuBuffer.USAGE_MAP_WRITE, upscaleInfoSize).also { compareInfo = it }
        mapInfo(info) { Std140Builder.intoBuffer(it).putVec2(uniforms[0], uniforms[1]).putFloat(uniforms[2]) }
        val infoBuffer = info.currentBuffer()
        forEachSplitColumn(left, right, split, width) { source, x, columns -> drawColumns(source, destinationView, pipeline, infoBuffer, x, columns, height) }
        info.rotate()
    }

    fun releaseCompare() {
        compareInfo?.close()
        compareInfo = null
    }

    private fun drawColumns(source: RenderTarget, destinationView: GpuTextureView, pipeline: RenderPipeline, info: GpuBuffer, x: Int, width: Int, height: Int) {
        val sourceView = source.colorTextureView ?: return
        withPass(compareLabel, destinationView) { pass ->
            pass.bindPipeline(pipeline)
            pass.enableScissor(x, 0, width, height)
            pass.bindSampler("InSampler", sourceView, FilterMode.LINEAR)
            pass.setUniform("UpscaleInfo", info)
            pass.drawTriangle()
        }
    }

    private fun build(pass: UpscalePass): RenderPipeline {
        val program = UpscaleProgram.of(pass)
        val builder = RenderPipeline.builder()
            .withLocation(resourceId(program.location))
            .withFragmentShader(resourceId(program.shader + SHADER_SUFFIX))
        for ((name, value) in program.defines) builder.withShaderDefine(name, value)
        builder.withShaderDefine("UPSCALE_UNIFORM_BLOCK")
        return builder.forScreenPass("UpscaleInfo", "InSampler").build()
    }

    private fun drawPass(source: RenderTarget, destination: RenderTarget, pipeline: RenderPipeline, info: GpuBuffer, filterMode: FilterMode) {
        val sourceView = source.colorTextureView ?: return
        val destinationView = destination.colorTextureView ?: return
        withPass(upscaleLabel, destinationView) { pass ->
            pass.bindPipeline(pipeline)
            pass.bindSampler("InSampler", sourceView, filterMode)
            pass.setUniform("UpscaleInfo", info)
            pass.drawTriangle()
        }
    }

    fun drawTaau(
        scaled: RenderTarget,
        history: RenderTarget,
        output: RenderTarget,
        reprojection: FloatArray,
        jitterX: Float,
        jitterY: Float,
        historyWeight: Float,
        fastHistory: Boolean,
        screen: RenderTarget?,
        handMask: HandMask? = null,
        reactive: ReactiveMask? = null,
        objectMotion: ObjectMotion? = null,
        referenceColor: OptionalTexture = NO_TEXTURE,
    ): Boolean {
        screenWritten = false
        var screenView = if (screen != null && dualOutputAvailable) screen.colorTextureView else null
        val colorReactive = referenceColor != NO_TEXTURE
        val pipeline = taauPipelines.select(handMask != null, reactive != null, objectMotion != null, objectMotion?.packed == true, fastHistory, screenView != null, colorReactive)
        if (taauPipelines.fellBack) screenView = null
        if (pipeline == null) return false
        val colorView = scaled.colorTextureView ?: return false
        val depthView = scaled.depthTextureView ?: return false
        val historyView = history.colorTextureView ?: return false
        val outputView = output.colorTextureView ?: return false
        if (!isPipelineReady(pipeline)) return false

        val info = taauInfo ?: MappableRingBuffer(taauLabel, GpuBuffer.USAGE_UNIFORM or GpuBuffer.USAGE_MAP_WRITE, taauInfoSize).also { taauInfo = it }
        val withHand = handMask?.let { maskView(0, it.withHand) }
        val withoutHand = handMask?.let { maskView(1, it.withoutHand) }
        if (handMask == null) {
            closeMaskView(0)
            closeMaskView(1)
        }

        val opaqueDepth = reactive?.let { maskView(2, it.opaqueDepth) }
        if (opaqueDepth == null) closeMaskView(2)
        val motionView = objectMotion?.let { maskView(3, it.texture) }
        if (motionView == null) closeMaskView(3)
        val referenceView = referenceColor?.let { maskView(4, it) }
        if (referenceView == null) closeMaskView(4)
        val motionRect = objectMotion?.rect ?: NO_MOTION_RECT
        mapInfo(info) {
            Std140Builder.intoBuffer(it)
                .putMat4f(reprojectionMatrix.set(reprojection))
                .putVec2(scaled.width.toFloat(), scaled.height.toFloat())
                .putVec2(output.width.toFloat(), output.height.toFloat())
                .putVec2(jitterX, jitterY)
                .putFloat(historyWeight)
                .putVec4(motionRect[0], motionRect[1], motionRect[2], motionRect[3])
        }

        val infoBuffer = info.currentBuffer()
        if (screenView != null) {
            withDualPass(taauLabel, outputView, screenView) { pass ->
                drawTaauPass(pass, pipeline, colorView, depthView, historyView, withHand, withoutHand, opaqueDepth, motionView, referenceView, infoBuffer)
            }
        } else {
            withPass(taauLabel, outputView) { pass ->
                drawTaauPass(pass, pipeline, colorView, depthView, historyView, withHand, withoutHand, opaqueDepth, motionView, referenceView, infoBuffer)
            }
        }

        info.rotate()
        screenWritten = screenView != null
        return true
    }

    private object TaauPipelines : TaauVariantBuilder<RenderPipeline> {
        override fun build(handMask: Boolean, reactive: Boolean, objectMotion: Boolean, packed: Boolean, fastHistory: Boolean, dual: Boolean, colorReactive: Boolean): RenderPipeline =
            buildTaau(handMask, reactive, objectMotion, packed, fastHistory, dual, colorReactive)

        //? if <26.2 {
        /*override fun usable(variant: Int, value: RenderPipeline): Boolean = dualOutputWorks(variant, value)
        *///?}
    }

    private fun drawTaauPass(
        pass: RenderPass,
        pipeline: RenderPipeline,
        colorView: GpuTextureView,
        depthView: GpuTextureView,
        historyView: GpuTextureView,
        withHand: GpuTextureView?,
        withoutHand: GpuTextureView?,
        opaqueDepth: GpuTextureView?,
        motionView: GpuTextureView?,
        referenceView: GpuTextureView?,
        info: GpuBuffer,
    ) {
        pass.bindPipeline(pipeline)
        pass.bindSampler("ColorSampler", colorView, FilterMode.NEAREST)
        pass.bindSampler("DepthSampler", depthView, FilterMode.NEAREST)
        pass.bindSampler("HistorySampler", historyView, FilterMode.LINEAR)
        if (withHand != null && withoutHand != null) {
            pass.bindSampler("HandDepthSampler", withHand, FilterMode.NEAREST)
            pass.bindSampler("NoHandDepthSampler", withoutHand, FilterMode.NEAREST)
        }

        if (opaqueDepth != null) pass.bindSampler("OpaqueDepthSampler", opaqueDepth, FilterMode.NEAREST)
        if (motionView != null) pass.bindSampler("ObjectMotionSampler", motionView, FilterMode.NEAREST)
        if (referenceView != null) pass.bindSampler("ReferenceColorSampler", referenceView, FilterMode.NEAREST)
        pass.setUniform("TaauInfo", info)
        pass.drawTriangle()
    }

    fun releaseTaau() {
        taauInfo?.close()
        taauInfo = null
        for (slot in maskViews.indices) closeMaskView(slot)
        taauPipelines.cache.clearFailures()
    }

    private fun maskView(slot: Int, texture: GpuTexture): GpuTextureView {
        val existing = maskViews[slot]
        if (existing != null && !existing.isClosed && existing.texture() === texture) return existing
        existing?.close()
        return RenderSystem.getDevice().createTextureView(texture).also { maskViews[slot] = it }
    }

    private fun closeMaskView(slot: Int) {
        maskViews[slot]?.close()
        maskViews[slot] = null
    }

    private fun buildTaau(handMask: Boolean, reactive: Boolean, motion: Boolean, packed: Boolean, fastHistory: Boolean, dual: Boolean, colorReactive: Boolean): RenderPipeline {
        val location = "pipeline/taau" + (if (handMask) "_hand_mask" else "") + (if (reactive) "_reactive" else "") + (if (motion) "_object_motion" else "") +
            (if (fastHistory) "_fast" else "") + (if (dual) "_dual" else "") + (if (colorReactive) "_color" else "")
        val builder = RenderPipeline.builder()
            .withLocation(resourceId(location))
            .withFragmentShader(resourceId("core/taau$SHADER_SUFFIX"))
        val samplers = arrayListOf("ColorSampler", "DepthSampler", "HistorySampler")
        TaauDefines.forEach(handMask, reactive, motion, packed, fastHistory, dual, colorReactive) { builder.withShaderDefine(it) }
        if (motion && packed) builder.withShaderDefine(PackedMotion.DEFINE, PackedMotion.RANGE)
        if (handMask) {
            samplers += "HandDepthSampler"
            samplers += "NoHandDepthSampler"
        }
        if (reactive) samplers += "OpaqueDepthSampler"
        if (motion) samplers += "ObjectMotionSampler"
        if (colorReactive) samplers += "ReferenceColorSampler"
        builder.withShaderDefine("TAAU_UNIFORM_BLOCK").withDepthRange()
        builder.forScreenPass("TaauInfo", *samplers.toTypedArray())
        if (dual) builder.withSecondColorTarget()
        return builder.build()
    }
}
//?}
