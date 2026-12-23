package dev.deftu.resowolution.temporal

import dev.deftu.resowolution.ResOwOlution
import dev.deftu.resowolution.compat.PackTaaState
import dev.deftu.resowolution.config.ResOwOlutionConfig
import dev.deftu.resowolution.render.HandMask
import dev.deftu.resowolution.render.ObjectMotion
import dev.deftu.resowolution.render.ReactiveMask
import dev.deftu.resowolution.util.DebugNumbers.millis
import dev.deftu.resowolution.util.Translations

//? if >=1.21 {
import com.mojang.blaze3d.pipeline.RenderTarget
//?} else {
/*import com.mojang.blaze3d.pipeline.RenderTarget
import dev.deftu.resowolution.render.GlUpscaler
*///?}

//? if >=1.21.11 || <1.21 {
import net.minecraft.client.Minecraft
//?}

object TemporalUpscaler {
    private const val NO_PROVIDER = -1
    private const val DESTROY_DELAY_FRAMES = 4L
    private const val RUNTIME_POLL_NANOS = 250_000_000L
    private const val TIMING_POLL_NANOS = 500_000_000L

    var status: TemporalStatus = TemporalStatus.OFF
        private set

    private var selectedProvider = NO_PROVIDER
    private var selectedVariant = 0
    private var requestedProvider = NO_PROVIDER
    private val failures = FailureMemory()
    private var frameRenderWidth = 0
    private var frameRenderHeight = 0
    private var frameDisplayWidth = 0
    private var frameDisplayHeight = 0
    private val providerVersions = arrayOfNulls<String>(NativeBridge.PROVIDER_XESS + 1)

    private var nativeChecked = false
    private var cachedNote: String? = null
    private var cachedDetail: String? = null
    private var cachedNoteText: String? = null
    private var nativeLoaded = false
    private var enabledMask = 0
    private var runtimeProvider = NO_PROVIDER
    private var runtimeState = RuntimeState.MISSING
    private var runtimePolledAt = 0L

    private class RetiredContext(val context: Long, val frame: Long)

    private val retired = ArrayDeque<RetiredContext>()
    private val resetTracker = HistoryResetTracker()

    private var frameIndex = 0L
    private var context = 0L
    private var contextProvider = NO_PROVIDER
    private var contextVariant = 0
    private var contextKind: VulkanBackendKind? = null
    private var contextRenderWidth = 0
    private var contextRenderHeight = 0
    private var contextDisplayWidth = 0
    private var contextDisplayHeight = 0
    private var contextVersion: String? = null

    private var labelName: String? = null
    private var labelVersion: String? = null
    private var labelNative = false
    private var labelText: String? = null
    private var nativeAaFrame = false

    private val timings = FloatArray(NativeBridge.TIMING_COUNT)
    private var timingsPolledAt = 0L
    private var timingsText: String? = null
    private var timingsTextRevision = -1
    private var timingsValid = false

    private var frameActive = false
    private val continuity = FrameContinuity()
    private var reset = true
    private var lastFrameNanos = 0L
    private var frameTimeMs = 0f
    private var evaluateResult = 0

    private val images = NativeBridge.imageHandles()
    private val imageInfo = NativeBridge.imageInfo()
    private val params = FloatArray(NativeBridge.PARAM_COUNT)
    private val recordEvaluate = CommandRecorder { commandBuffer ->
        evaluateResult = NativeBridge.evaluate(context, commandBuffer, images, imageInfo, params, reset)
    }

    private fun decide(
        provider: Int,
        scaling: Boolean,
        nativeLoaded: Boolean,
        enabledMask: Int,
        runtimeState: RuntimeState,
        downloadApproved: Boolean,
        failed: Boolean,
        addonMissing: Boolean,
        nativeAa: Boolean,
    ): TemporalStatus {
        if (!nativeLoaded) return TemporalStatus.UNSUPPORTED
        if (addonMissing) return TemporalStatus.ADDON_NEEDED
        when (runtimeState) {
            RuntimeState.MISSING -> return if (downloadApproved) TemporalStatus.DOWNLOAD_NEEDED else TemporalStatus.DOWNLOAD_NOT_APPROVED
            RuntimeState.DOWNLOADING -> return TemporalStatus.DOWNLOADING
            RuntimeState.FAILED -> return TemporalStatus.DOWNLOAD_FAILED
            RuntimeState.READY -> {}
        }

        if (enabledMask and NativeBridge.providerBit(provider) == 0) return TemporalStatus.RESTART_NEEDED
        if (failed) return TemporalStatus.FAILED
        if (!scaling && !nativeAa) return TemporalStatus.UNSCALED
        return TemporalStatus.ACTIVE
    }

    fun allowsTemporal(packTaa: PackTaaState): Boolean = packTaa != PackTaaState.PACK_TAA

    fun builtInStatus(enabled: Boolean, mode: UpscalerMode, packTaa: PackTaaState): TemporalStatus =
        if (enabled && mode == UpscalerMode.TAAU && !allowsTemporal(packTaa)) TemporalStatus.PACK_TAA else TemporalStatus.OFF

    fun keepsFullScalePath(enabled: Boolean, mode: UpscalerMode, packTaa: PackTaaState, nativeAa: Boolean = false): Boolean {
        if (!enabled) return false
        if (nativeAa && mode != UpscalerMode.SPATIAL && allowsTemporal(packTaa)) return true
        return mode == UpscalerMode.TAAU && (packTaa == PackTaaState.NO_TAA || packTaa == PackTaaState.FORCED_OFF)
    }

    // displayName and providerVersion keep their instance until they change.
    @Suppress("AvoidReferentialEquality")
    fun debugName(): String? {
        if (status == TemporalStatus.OFF) return null
        val name = ResOwOlutionConfig.snapshot.upscaler.displayName
        val version = contextVersion
        val native = nativeAaFrame && status == TemporalStatus.ACTIVE
        if (version == null && !native) return name
        if (name !== labelName || version !== labelVersion || native != labelNative) {
            labelName = name
            labelVersion = version
            labelNative = native
            labelText = upscalerLabel(name, version, native)
        }

        return labelText
    }

    fun debugTimings(): String? {
        if (status != TemporalStatus.ACTIVE || context == 0L) return null
        pollTimings()
        if (timingsTextRevision != timingsRevision) {
            timingsTextRevision = timingsRevision
            timingsText = if (timingsValid) {
                Translations.get("resowolution.debug.gpu_time_temporal", millis(timings[0].toDouble()), millis(timings[1].toDouble()), millis(timings[2].toDouble()))
            } else {
                null
            }
        }

        return timingsText
    }

    var timingsRevision = 0
        private set

    fun gpuMillis(): Float {
        if (status != TemporalStatus.ACTIVE || context == 0L) return -1f
        pollTimings()
        return if (timingsValid) timings[0] + timings[1] + timings[2] else -1f
    }

    val renderWidth: Int
        get() = frameRenderWidth

    val renderHeight: Int
        get() = frameRenderHeight

    fun providerVersion(provider: Int): String? = providerVersions.getOrNull(provider)

    private fun pollTimings() {
        val now = System.nanoTime()
        if (now - timingsPolledAt < TIMING_POLL_NANOS) return
        timingsPolledAt = now
        timingsValid = NativeBridge.timings(context, timings)
        timingsRevision++
    }

    fun probeStatus(provider: Int): TemporalStatus =
        currentStatus(provider, true, PackTaaState.NO_PACK, false, provider == selectedProvider && failures.message != null)

    fun probeDetail(provider: Int, status: TemporalStatus): String? = when (status) {
        TemporalStatus.FAILED -> failures.message
        TemporalStatus.DOWNLOAD_FAILED -> RuntimeDownloader.lastError(provider)
        else -> null
    }

    // The note keeps its instance until the status or language changes.
    @Suppress("AvoidReferentialEquality")
    fun debugNote(): String? {
        val note = status.note ?: return null
        val detail = when (status) {
            TemporalStatus.FAILED -> failures.message
            TemporalStatus.DOWNLOAD_FAILED -> ResOwOlutionConfig.snapshot.upscaler.provider?.let(RuntimeDownloader::lastError)
            else -> null
        }

        if (detail.isNullOrBlank()) return note
        if (note !== cachedNote || detail != cachedDetail) {
            cachedNote = note
            cachedDetail = detail
            cachedNoteText = "$note: $detail"
        }

        return cachedNoteText
    }

    @JvmStatic
    fun beginFrame(
        renderWidth: Int,
        renderHeight: Int,
        displayWidth: Int,
        displayHeight: Int,
        scaling: Boolean,
        packTaa: PackTaaState,
        nativeAa: Boolean = false,
    ): Boolean {
        val config = ResOwOlutionConfig.snapshot
        val enabled = config.enabled
        val mode = config.upscaler
        val provider = if (enabled) mode.provider else null
        val selected = provider ?: NO_PROVIDER
        if (selected != selectedProvider) {
            selectedProvider = selected
            requestedProvider = NO_PROVIDER
            failures.clear()
        }
        val variant = if (provider != null) config.variant(provider) else 0
        if (variant != selectedVariant) {
            selectedVariant = variant
            failures.clear()
        }
        frameRenderWidth = renderWidth
        frameRenderHeight = renderHeight
        frameDisplayWidth = displayWidth
        frameDisplayHeight = displayHeight
        failures.check(selected, renderWidth, renderHeight, displayWidth, displayHeight)

        frameIndex++
        destroyRetired()

        status = if (provider == null) builtInStatus(enabled, mode, packTaa) else currentStatus(provider, scaling, packTaa, nativeAa, failures.message != null)
        if (provider != null && (status.requestsDownload || status == TemporalStatus.DOWNLOAD_FAILED) && requestedProvider != provider) {
            requestedProvider = provider
            RuntimeDownloader.request(provider)
            runtimeProvider = NO_PROVIDER
        }

        if (provider == null || status != TemporalStatus.ACTIVE) {
            deactivate()
            return false
        }

        return activate(provider, variant, renderWidth, renderHeight, displayWidth, displayHeight)
    }

    private fun currentStatus(provider: Int, scaling: Boolean, packTaa: PackTaaState, nativeAa: Boolean, failed: Boolean): TemporalStatus {
        if (!allowsTemporal(packTaa)) return TemporalStatus.PACK_TAA
        if (!VulkanAccess.isVulkan) return TemporalStatus.NEEDS_VULKAN
        if (!nativeChecked && !TemporalRuntime.isResolved) return TemporalStatus.OFF

        val nativeLoaded = nativeLoaded()
        val addonMissing = provider == NativeBridge.PROVIDER_DLSS && !DlssAddon.installed
        return decide(
            provider = provider,
            scaling = scaling,
            nativeLoaded = nativeLoaded,
            enabledMask = if (nativeLoaded) enabledMask else 0,
            runtimeState = if (nativeLoaded && !addonMissing) runtimeState(provider) else RuntimeState.MISSING,
            downloadApproved = ResOwOlutionConfig.snapshot.downloadApproved(provider),
            failed = failed,
            addonMissing = addonMissing,
            nativeAa = nativeAa,
        )
    }

    private fun nativeLoaded(): Boolean {
        if (!nativeChecked) {
            if (!TemporalRuntime.isResolved) return false
            nativeLoaded = RuntimeDownloader.platformSupported && NativeBridge.isLoaded
            enabledMask = TemporalRuntime.resolvedProviderMask()
            nativeChecked = true
        }

        return nativeLoaded
    }

    private fun runtimeState(provider: Int): RuntimeState {
        val now = System.nanoTime()
        if (provider != runtimeProvider || (runtimeState != RuntimeState.READY && now - runtimePolledAt >= RUNTIME_POLL_NANOS)) {
            runtimeProvider = provider
            runtimeState = RuntimeDownloader.state(provider)
            runtimePolledAt = now
        }

        return runtimeState
    }

    private fun fail(message: String) {
        failures.record(message, selectedProvider, frameRenderWidth, frameRenderHeight, frameDisplayWidth, frameDisplayHeight)
        status = TemporalStatus.FAILED
        ResOwOlution.LOGGER.error("Temporal upscaling stopped and fell back to the spatial filter: {}", message)
    }

    private fun activate(provider: Int, variant: Int, renderWidth: Int, renderHeight: Int, displayWidth: Int, displayHeight: Int): Boolean {
        frameActive = false
        val created = ensureContext(provider, variant, renderWidth, renderHeight, displayWidth, displayHeight)
        if (context == 0L) {
            deactivate()
            return false
        }

        val wasActive = continuity.begin()

        nativeAaFrame = renderWidth == displayWidth && renderHeight == displayHeight
        TemporalFrame.configure(renderWidth, renderHeight, displayWidth, displayHeight)
        TemporalFrame.jitterEnabled = true
        TemporalFrame.beginFrame()

        val now = System.nanoTime()
        frameTimeMs = if (wasActive && lastFrameNanos != 0L) (now - lastFrameNanos) / 1_000_000f else 0f
        lastFrameNanos = now

        reset = shouldResetHistory(created || !wasActive)
        if (reset) {
            TemporalFrame.resetHistory()
        }

        frameActive = true
        return true
    }

    private fun deactivate() {
        frameActive = false
        nativeAaFrame = false
        continuity.stop()
        TemporalFrame.jitterEnabled = false
        retireContext()
        resetTracker.clear()
        closeViews()
    }

    private fun ensureContext(provider: Int, variant: Int, renderWidth: Int, renderHeight: Int, displayWidth: Int, displayHeight: Int): Boolean {
        if (context != 0L && provider == contextProvider && variant == contextVariant && renderWidth == contextRenderWidth && renderHeight == contextRenderHeight &&
            displayWidth == contextDisplayWidth && displayHeight == contextDisplayHeight
        ) return false

        retireContext()
        val kind = VulkanAccess.backendKind
        val handles = VulkanAccess.handles()
        if (kind == null || handles == null) {
            fail(Translations.get("resowolution.temporal.error.no_vulkan_device"))
            return false
        }

        val created = try {
            NativeBridge.createContext(
                provider,
                handles.instance,
                handles.physicalDevice,
                handles.device,
                handles.getInstanceProcAddr,
                handles.getDeviceProcAddr,
                renderWidth,
                renderHeight,
                displayWidth,
                displayHeight,
                kind.contextFlags,
                variant,
            )
        } catch (t: Throwable) {
            ResOwOlution.LOGGER.error("Couldn't create the temporal upscaler", t)
            0L
        }

        if (created == 0L) {
            fail(Translations.get("resowolution.temporal.error.create_failed", nativeError()))
            return false
        }

        context = created
        contextProvider = provider
        contextVariant = variant
        contextVersion = try {
            NativeBridge.providerVersion(created)
        } catch (_: Throwable) {
            null
        }
        providerVersions[provider] = contextVersion
        ResOwOlution.LOGGER.info("Created the {} upscaler, provider version {}", ResOwOlutionConfig.snapshot.upscaler.displayName, contextVersion ?: "unknown")
        contextKind = kind
        contextRenderWidth = renderWidth
        contextRenderHeight = renderHeight
        contextDisplayWidth = displayWidth
        contextDisplayHeight = displayHeight
        return true
    }

    private fun retireContext() {
        if (context == 0L) return
        retired.addLast(RetiredContext(context, frameIndex))
        context = 0L
        contextProvider = NO_PROVIDER
        contextVersion = null
        timingsText = null
        timingsTextRevision = timingsRevision
        timingsValid = false
    }

    // Must run before the game destroys the Vulkan device. Retired contexts may still be in flight,
    // so the device has to go idle first.
    @JvmStatic
    fun shutdown() {
        retireContext()
        if (retired.isNotEmpty()) {
            VulkanAccess.handles()?.let { NativeBridge.waitIdle(it.device, it.getDeviceProcAddr) }
            while (retired.isNotEmpty()) {
                val oldest = retired.removeFirst()
                try {
                    NativeBridge.destroyContext(oldest.context)
                } catch (t: Throwable) {
                    ResOwOlution.LOGGER.error("Couldn't destroy a temporal upscaler", t)
                }
            }
        }
        closeViews()
    }

    private fun destroyRetired() {
        while (retired.isNotEmpty()) {
            val oldest = retired.first()
            if (frameIndex - oldest.frame < DESTROY_DELAY_FRAMES) return
            retired.removeFirst()
            try {
                NativeBridge.destroyContext(oldest.context)
            } catch (t: Throwable) {
                ResOwOlution.LOGGER.error("Couldn't destroy a temporal upscaler", t)
            }
        }
    }

    @JvmStatic
    fun evaluate(
        scaled: RenderTarget,
        main: RenderTarget,
        handMask: HandMask? = null,
        reactive: ReactiveMask? = null,
        objectMotion: ObjectMotion? = null,
        //? if <1.21 {
        /*depth: Int = GlUpscaler.sceneDepthTexture,
        *///?}
    ): Boolean {
        if (!frameActive) return false
        frameActive = false

        //? if >=1.21.11 {
        val put = TemporalImages.put(images, imageInfo, scaled, main, handMask, reactive, objectMotion)
        //?} else if >=1.21 {
        /*val put = false
        *///?} else {
        /*val put = TemporalImages.put(images, imageInfo, scaled, main, handMask, reactive, objectMotion, depth)
        *///?}
        if (!put) {
            fail(Translations.get("resowolution.temporal.error.not_vulkan_images"))
            deactivate()
            return false
        }

        val jitter = TemporalFrame.jitterPixels
        params[0] = jitter.x
        params[1] = jitter.y
        params[2] = frameTimeMs
        params[3] = ResOwOlutionConfig.snapshot.sharpness
        params[4] = TemporalFrame.near
        params[5] = TemporalFrame.far
        params[6] = TemporalFrame.fovY
        TemporalFrame.viewProj.copyInto(params, 7)
        TemporalFrame.prevViewProj.copyInto(params, 23)
        if (!VulkanAccess.isDepthZeroToOne) {
            DepthRange.glToZeroToOne(params, 7)
            DepthRange.glToZeroToOne(params, 23)
        }
        contextKind?.adaptParams(params)

        evaluateResult = -1
        val recorded = VulkanAccess.record(recordEvaluate)
        if (!recorded || evaluateResult != 0) {
            fail(if (recorded) Translations.get("resowolution.temporal.error.upscale_failed", nativeError()) else Translations.get("resowolution.temporal.error.record_failed"))
            deactivate()
            return false
        }

        reset = false
        return true
    }

    private fun nativeError(): String = NativeBridge.lastError().ifBlank { Translations.get("resowolution.temporal.error.no_details") }

    private fun closeViews() {
        //? if >=1.21.11 || <1.21 {
        TemporalImages.close()
        //?}
    }

    private fun shouldResetHistory(contextChanged: Boolean): Boolean {
        //? if >=1.21.11 {
        val minecraft = Minecraft.getInstance()
        val level = minecraft.level
        //? if >=26.2 {
        val position = minecraft.gameRenderer.mainCamera().position()
        //?} else {
        /*val position = minecraft.gameRenderer.mainCamera.position()
        *///?}
        return resetTracker.shouldReset(contextChanged, level, level?.dimension(), position.x, position.y, position.z)
        //?} else if >=1.21 {
        /*return true
        *///?} else {
        /*val minecraft = Minecraft.getInstance()
        val level = minecraft.level
        val camera = minecraft.cameraEntity ?: return true
        return resetTracker.shouldReset(contextChanged, level, level?.dimension?.id, camera.x, camera.y, camera.z)
        *///?}
    }
}
