package dev.deftu.resowolution.render

import dev.deftu.resowolution.config.ConfigSnapshot
import dev.deftu.resowolution.config.ResOwOlutionConfig
import dev.deftu.resowolution.temporal.TaauSession
import dev.deftu.resowolution.temporal.TemporalFrame
import dev.deftu.resowolution.temporal.UpscalerMode
import dev.deftu.resowolution.temporal.upscalerLabel
import net.minecraft.client.Minecraft

//? if >=1.21 {
import com.mojang.blaze3d.pipeline.RenderTarget
//?} else {
/*import dev.deftu.resowolution.temporal.TaauMath
import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.platform.GlStateManager
import org.lwjgl.BufferUtils
import org.lwjgl.opengl.GL11
*///?}

//? if =1.21.11 {
/*import dev.deftu.resowolution.temporal.VulkanAccess
*///?}

object TaauUpscaler {
    //? if <1.21.11 {
    /*internal const val SCENE_DEPTH = -1
    *///?}

    private val COPY = listOf(UpscalePass.upscale(ScaleFilter.NEAREST.ordinal, linearSampling = false))
    private val SHARPEN = listOf(UpscalePass.FSR_RCAS)

    private val session = TaauSession()
    private val timer = GpuPassTimer("TAA")
    private val history = arrayOfNulls<RenderTarget>(2)
    private var current = 0
    private var failed = false
    var renderWidth = 0
        private set
    var renderHeight = 0
        private set
    private var nativeAa = false
    private var nativeAaSource: String? = null
    private var nativeAaName = ""
    //? if =1.21.11 {
    /*private val adaptedReprojection = FloatArray(16)
    *///?}

    @JvmStatic
    val isActive: Boolean
        get() = session.isActive

    fun debugTimings(): String? = if (session.isActive) timer.debugText else null

    /** Negative when unknown. */
    fun gpuMillis(): Double = if (session.isActive) timer.millis else -1.0

    val timingsRevision: Int
        get() = timer.revision

    fun debugName(): String? = when {
        !session.isActive -> null
        nativeAa -> nativeAaName()
        else -> UpscalerMode.TAAU.displayName
    }

    // displayName returns the same instance until the language changes.
    @Suppress("AvoidReferentialEquality")
    private fun nativeAaName(): String {
        val name = UpscalerMode.TAAU.displayName
        if (name !== nativeAaSource) {
            nativeAaSource = name
            nativeAaName = upscalerLabel(name, null, nativeAa = true)
        }

        return nativeAaName
    }

    @JvmStatic
    fun beginFrame(scaled: RenderTarget, displayWidth: Int, displayHeight: Int, config: ConfigSnapshot): Boolean {
        if (!beginFrame(scaled.width, scaled.height, displayWidth, displayHeight, config)) return false
        //? if <1.21 {
        /*if (GlUpscaler.attachSceneDepth(scaled)) session.requestReset()
        *///?}
        return true
    }

    @JvmStatic
    fun beginFrame(
        renderWidth: Int,
        renderHeight: Int,
        displayWidth: Int,
        displayHeight: Int,
        config: ConfigSnapshot = ResOwOlutionConfig.snapshot,
    ): Boolean {
        if (!canRun(config)) {
            session.deactivate()
            return false
        }

        this.renderWidth = renderWidth
        this.renderHeight = renderHeight
        nativeAa = renderWidth == displayWidth && renderHeight == displayHeight
        val minecraft = Minecraft.getInstance()
        //? if >=1.21 {
        val level = minecraft.level
        val dimension = level?.dimension()
        val camera = minecraft.cameraEntity?.position()
        //?} else {
        /*val level = minecraft.level
        val dimension = level?.dimension?.id
        val camera = minecraft.cameraEntity
        *///?}
        session.begin(
            renderWidth,
            renderHeight,
            displayWidth,
            displayHeight,
            level,
            dimension,
            if (camera != null) camera.x else 0.0,
            if (camera != null) camera.y else 0.0,
            if (camera != null) camera.z else 0.0,
        )
        return true
    }

    private fun canRun(config: ConfigSnapshot): Boolean {
        if (failed || config.upscaler != UpscalerMode.TAAU) return false
        //? if >=1.21 {
        return true
        //?} else {
        /*return !Minecraft.getInstance().options.anaglyph
        *///?}
    }

    @JvmStatic
    fun draw(
        scaled: RenderTarget,
        main: RenderTarget,
        config: ConfigSnapshot,
        handMask: HandMask? = null,
        reactive: ReactiveMask? = null,
        objectMotion: ObjectMotion? = null,
        //? if <1.21.11 {
        /*depth: Int = SCENE_DEPTH,
        *///?}
    ): Boolean {
        if (scaled.width != renderWidth || scaled.height != renderHeight) session.requestReset()
        session.useHandMask(handMask != null)
        if (!session.prepare()) {
            session.deactivate()
            return false
        }

        val previous = historyTarget(1 - current, main.width, main.height)
        val next = historyTarget(current, main.width, main.height)
        val jitter = TemporalFrame.jitterPixels
        //? if =1.21.11 {
        /*val kind = VulkanAccess.backendKind
        val reprojection = if (kind != null && kind.upright) adaptedReprojection.also { kind.adaptTaauReprojection(session.reprojection, it) } else session.reprojection
        val jitterY = if (kind != null) kind.taauJitterY(jitter.y) else jitter.y
        *///?} else {
        val reprojection = session.reprojection
        val jitterY = jitter.y
        //?}
        val fastHistory = config.taauHistoryFilter == TaauHistoryFilter.FAST
        val sharpness = config.sharpness
        val screen = if (sharpness > 0f) null else main
        timer.begin()
        //? if >=1.21.11 {
        val drawn = GpuUpscaler.drawTaau(scaled, previous, next, reprojection, jitter.x, jitterY, session.historyWeight, fastHistory, screen, handMask, reactive, objectMotion, OpaqueDepth.referenceColor)
        val wroteScreen = GpuUpscaler.screenWritten
        //?} else {
        /*val drawn = GlUpscaler.drawTaau(scaled, depth, previous, next, reprojection, jitter.x, jitterY, session.historyWeight, fastHistory, screen, handMask, reactive, objectMotion, OpaqueDepth.referenceColor)
        val wroteScreen = screen != null && screen.colorTextureId > 0
        *///?}
        if (!drawn) {
            timer.end()
            failed = true
            session.deactivate()
            return false
        }

        session.finish()
        current = 1 - current
        if (sharpness > 0f) {
            UpscaleBackend.draw(next, main, SHARPEN, sharpness)
        } else if (!wroteScreen && !RenderTargets.copyColor(next, main)) {
            UpscaleBackend.draw(next, main, COPY, sharpness)
        }
        timer.end()
        return true
    }

    @JvmStatic
    fun deactivate() {
        session.deactivate()
    }

    fun release() {
        session.deactivate()
        failed = false
        UpscaleBackend.releaseTaau()
        timer.release()
        for (i in history.indices) {
            history[i]?.destroyBuffers()
            history[i] = null
        }
    }

    private fun historyTarget(index: Int, width: Int, height: Int): RenderTarget {
        val existing = history[index]
        if (existing == null) {
            session.requestReset()
            return RenderTargets.createColor(width, height).also { history[index] = it }
        }

        if (existing.width != width || existing.height != height) {
            session.requestReset()
            RenderTargets.resize(existing, width, height)
        }

        return existing
    }

    //? if <1.21 {
    /*private const val NEAR = 0.05f

    private val projection = FloatArray(16)
    private val modelView = FloatArray(16)
    private val matrixBuffer = BufferUtils.createFloatBuffer(16)

    val depthTextureId: Int
        get() = GlUpscaler.sceneDepthTexture

    @JvmStatic
    fun drawFrom(
        scaled: RenderTarget,
        depth: Int,
        handMask: HandMask?,
        main: RenderTarget,
        objectMotion: ObjectMotion? = null,
        config: ConfigSnapshot = ResOwOlutionConfig.snapshot,
    ): Boolean = draw(scaled, main, config, handMask, null, objectMotion, depth)

    @JvmStatic
    fun applyJitter() {
        if (isActive) GlStateManager.translatef(session.jitterNdcX, session.jitterNdcY, 0f)
    }

    @JvmStatic
    fun captureCamera(tickDelta: Float, far: Float) {
        if (!isActive) return
        val camera = Minecraft.getInstance().cameraEntity ?: return
        readMatrix(GL11.GL_PROJECTION_MATRIX, projection)
        readMatrix(GL11.GL_MODELVIEW_MATRIX, modelView)
        TaauMath.removeJitter(projection, session.jitterNdcX, session.jitterNdcY)
        TemporalFrame.record(
            projection,
            modelView,
            camera.xo + (camera.x - camera.xo) * tickDelta,
            camera.yo + (camera.y - camera.yo) * tickDelta,
            camera.zo + (camera.z - camera.zo) * tickDelta,
            NEAR,
            far,
        )
    }

    private fun readMatrix(name: Int, out: FloatArray) {
        matrixBuffer.clear()
        GlStateManager.getFloat(name, matrixBuffer)
        matrixBuffer.get(out)
    }
    *///?}
}
