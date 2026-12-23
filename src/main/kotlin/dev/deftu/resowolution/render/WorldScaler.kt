package dev.deftu.resowolution.render

import dev.deftu.resowolution.compat.IrisCompat
import dev.deftu.resowolution.compat.PackTaaState
import dev.deftu.resowolution.config.ConfigSnapshot
import dev.deftu.resowolution.config.ResOwOlutionConfig
import dev.deftu.resowolution.temporal.TemporalUpscaler
import dev.deftu.resowolution.temporal.VulkanBackendKind
import kotlin.math.max
import kotlin.math.roundToInt

//? if >=1.21.11 {
import dev.deftu.resowolution.temporal.VulkanAccess
//?}

//? if =1.21.11 {
/*import dev.deftu.resowolution.temporal.vulkanmod.VulkanModTargets
*///?}

//? if >=1.21 {
import com.mojang.blaze3d.pipeline.RenderTarget
//?} else {
/*import dev.deftu.resowolution.compat.ArgentumCompat
import dev.deftu.resowolution.compat.CeraCompat
import com.mojang.blaze3d.pipeline.RenderTarget
*///?}

object WorldScaler {
    //? if >=1.21 {
    private const val IS_LEGACY_GL_121 = false
    //?} else {
    /*private const val IS_LEGACY_GL_121 = true
    *///?}

    private val swapper by lazy(LazyThreadSafetyMode.NONE) { FieldSwapper(RenderTargets.type) }

    private var target: RenderTarget? = null
    private var holdsResources = false
    private var appliedScale = 1f

    private val dynamicResolution = DynamicResolutionController()
    private var dynamicActive = false
    private var dynamicScale = 100f
    private var lastFrameNanos = 0L
    private var temporalFrame = false
    private var taauFrame = false
    private var gpuDefaultsChecked = false
    private var objectMotionRendered = false
    private var frameConfig = ResOwOlutionConfig.snapshot

    @JvmStatic
    var objectMotion: ObjectMotion? = null
        private set

    @JvmStatic
    var isSwapped = false
        private set

    @JvmStatic
    val scale: Float
        get() = scale(ResOwOlutionConfig.snapshot)

    @JvmStatic
    fun scaled(size: Int): Int = scaled(size, scale)

    internal fun scale(config: ConfigSnapshot): Float = when {
        !config.enabled -> 1f
        dynamicActive -> dynamicScale / 100f
        else -> config.renderScale / 100f
    }

    internal fun scaled(size: Int, scale: Float): Int = (size * scale).roundToInt().coerceIn(1, max(1, RenderTargets.maxTextureSize))

    //? if <1.21 {
    /*/^* Must run before Argentum picks its framebuffer for the frame. ^/
    @JvmStatic
    fun beforeFrame() {
        if (ResOwOlutionConfig.snapshot.enabled) ArgentumCompat.requestFramebuffer()
    }
    *///?}

    @JvmStatic
    fun beginWorld(main: RenderTarget) {
        if (!gpuDefaultsChecked) {
            gpuDefaultsChecked = true
            ResOwOlutionConfig.applyIntegratedGpuDefaults(IntegratedGpu.detect())
        }
        val config = ResOwOlutionConfig.snapshot
        frameConfig = config
        updateDynamicScale(config)
        objectMotion = null
        objectMotionRendered = false
        //? if <1.21 {
        /*if (CeraCompat.beginWorld(main)) {
            holdsResources = true
            target?.destroyBuffers()
            target = null
            temporalFrame = false
            taauFrame = false
            EntityMotion.beginFrame(false, true, null)
            return
        }
        *///?}
        val scale = scale(config)
        val packTaa = IrisCompat.packTaaState()
        val width = scaled(main.width, scale)
        val height = scaled(main.height, scale)
        if (scale != appliedScale || RenderTargets.worldTargetsStale(width, height)) {
            appliedScale = scale
            RenderTargets.resizeWorldTargets()
        }

        val nativeAa = config.nativeAa
        val fullScalePath = TemporalUpscaler.keepsFullScalePath(config.enabled, config.upscaler, packTaa, nativeAa)
        if ((scale == 1f && !fullScalePath) || !RenderTargets.canScale) {
            release(main)
            temporalFrame = TemporalUpscaler.beginFrame(width, height, main.width, main.height, false, packTaa)
            EntityMotion.beginFrame(false, false, null)
            return
        }

        //? if <1.21 {
        /*if (!ArgentumCompat.keepsFramebuffer()) {
            temporalFrame = false
            taauFrame = false
            OpaqueDepth.beginFrame(null, false, false, config)
            EntityMotion.beginFrame(false, IrisCompat.isShaderPackInUse, null)
            return
        }
        *///?}

        holdsResources = true
        val scaledTarget = target ?: RenderTargets.create(width, height).also { target = it }
        if (scaledTarget.width != width || scaledTarget.height != height) {
            RenderTargets.resize(scaledTarget, width, height)
        }

        temporalFrame = TemporalUpscaler.beginFrame(width, height, main.width, main.height, scale != 1f, packTaa, nativeAa)
        //? if <1.21 {
        /*if (temporalFrame) GlUpscaler.attachSceneDepth(scaledTarget)
        *///?}
        taauFrame = beginTaau(scaledTarget, main, packTaa, config)
        OpaqueDepth.beginFrame(main, taauFrame || temporalFrame, temporalFrame, config)
        EntityMotion.beginFrame(
            !isCeraActive && config.entityMotion && (taauFrame || temporalFrame),
            IrisCompat.isShaderPackInUse,
            backendKind(),
        )
        if (scale == 1f && !taauFrame && !temporalFrame) return
        swapToScaled(main, scaledTarget)
        //? if <1.21.11 {
        /*main.bindWrite(true)
        *///?}
    }

    private fun beginTaau(scaledTarget: RenderTarget, main: RenderTarget, packTaa: PackTaaState, config: ConfigSnapshot): Boolean {
        if (TemporalUpscaler.allowsTemporal(packTaa)) {
            return TaauUpscaler.beginFrame(scaledTarget, main.width, main.height, config)
        }

        if (TaauUpscaler.isActive) {
            TaauUpscaler.release()
        }

        return false
    }

    // Upscales before the hand, so the hand, F3 crosshair and glowing outlines stay at full resolution.
    @JvmStatic
    fun beforeHand(main: RenderTarget) {
        if (!isSwapped) return
        if (!temporalFrame && !taauFrame) {
            finish(main, null, null)
            FrameGpuTimer.end()
            return
        }

        val handMask = IrisCompat.handMask()
        val ownReactive = OpaqueDepth.finish()
        val reactive = IrisCompat.reactiveMask() ?: ownReactive
        //? if >=1.21.11 || <1.21 {
        if (temporalFrame) {
            temporalFrame = false
            val scaledTarget = target ?: return
            swapToMain(main, scaledTarget)
            renderObjectMotion(scaledTarget, colorReactive = true)
            if (TemporalUpscaler.evaluate(scaledTarget, main, handMask, reactive, objectMotion)) {
                CompareView.afterUpscale(scaledTarget, main)
                //? if <1.21 {
                /*main.bindWrite(true)
                *///?}
                FrameGpuTimer.end()
                return
            }
            swapToScaled(main, scaledTarget)
        }
        //?}

        if (!taauFrame) return
        finish(main, handMask, reactive)
        FrameGpuTimer.end()
    }

    @JvmStatic
    fun endWorld(main: RenderTarget) {
        finish(main, null, null)
        FrameGpuTimer.end()
        CompareView.endWorld(main)
    }

    private fun finish(main: RenderTarget, handMask: HandMask?, reactive: ReactiveMask?) {
        temporalFrame = false
        if (!isSwapped) return
        val scaledTarget = target ?: return
        swapToMain(main, scaledTarget)
        val taau = taauFrame
        taauFrame = false
        val config = frameConfig
        if (!taau || !TaauUpscaler.draw(scaledTarget, main, config, handMask, reactive, renderObjectMotion(scaledTarget, colorReactive = false))) {
            UpscaleBackend.draw(scaledTarget, main, UpscaleChain.build(config.filter, config.sharpness, IS_LEGACY_GL_121), config.sharpness)
        }
        CompareView.afterUpscale(scaledTarget, main)
        //? if <1.21.11 {
        /*main.bindWrite(true)
        *///?}
    }

    // Vendor upscalers read reactive pixels from the motion image, so [colorReactive] folds the color check in. TAA does that check itself.
    private fun renderObjectMotion(scaledTarget: RenderTarget, colorReactive: Boolean): ObjectMotion? {
        if (objectMotionRendered) return objectMotion
        objectMotionRendered = true
        val count = EntityMotion.count
        if (count <= 0 && !(colorReactive && OpaqueDepth.referenceColor != NO_TEXTURE)) return null
        var depth = EntityMotion.preEntityDepth
        var maskMode = EntityMotion.maskMode && depth != NO_TEXTURE
        var records = EntityMotion.upload(maskMode)
        if (maskMode && !EntityMotion.preEntityDepthCovers(records, EntityMotion.uploadedEntities + EntityMotion.uploadedReactive, scaledTarget.width, scaledTarget.height)) {
            depth = NO_TEXTURE
            maskMode = false
            records = EntityMotion.upload(false)
        }
        val motion = EntityMotionPass.render(scaledTarget, depth, records, EntityMotion.uploadedEntities, EntityMotion.uploadedNameTags, maskMode, colorReactive)
        objectMotion = motion
        return motion
    }

    private fun swapToScaled(main: RenderTarget, scaledTarget: RenderTarget) {
        //? if =1.21.11 {
        /*VulkanModTargets.redirectTo(scaledTarget)
        *///?}
        swapper.swap(main, scaledTarget)
        isSwapped = true
    }

    private fun swapToMain(main: RenderTarget, scaledTarget: RenderTarget) {
        swapper.swap(main, scaledTarget)
        isSwapped = false
        //? if =1.21.11 {
        /*VulkanModTargets.release()
        *///?}
    }

    private fun updateDynamicScale(config: ConfigSnapshot) {
        val now = System.nanoTime()
        val frameTime = now - lastFrameNanos
        lastFrameNanos = now
        val wanted = config.enabled && config.dynamicResolution
        if (wanted != dynamicActive) {
            dynamicActive = wanted
            dynamicScale = config.renderScale
            dynamicResolution.reset(dynamicScale)
            return
        }

        if (!dynamicActive) return
        FrameGpuTimer.begin(dynamicResolution, now)
        dynamicScale = dynamicResolution.onFrame(
            frameTime,
            now,
            config.targetFps,
            config.minScale,
            config.maxScale,
            IrisCompat.isShaderPackInUse || isCeraActive,
        )
    }

    internal fun dynamicResolutionDebugLine(): String? = if (dynamicActive) dynamicResolution.debugLine() else null

    //? if >=1.21 {
    private val isCeraActive: Boolean
        get() = false
    //?} else {
    /*private val isCeraActive: Boolean
        get() = CeraCompat.isEngineActive
    *///?}

    //? if >=1.21.11 {
    private fun backendKind(): VulkanBackendKind? = VulkanAccess.backendKind
    //?} else {
    /*private fun backendKind(): VulkanBackendKind? = null
    *///?}

    private fun release(main: RenderTarget) {
        if (!holdsResources) return
        holdsResources = false
        val scaledTarget = target
        if (isSwapped && scaledTarget != null) swapToMain(main, scaledTarget)
        isSwapped = false
        //? if =1.21.11 {
        /*VulkanModTargets.release()
        *///?}
        scaledTarget?.destroyBuffers()
        target = null
        UpscaleBackend.release()
        TaauUpscaler.release()
        OpaqueDepth.release()
        EntityMotion.release()
        EntityMotionPass.release()
        objectMotion = null
    }
}
