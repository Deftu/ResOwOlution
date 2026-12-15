package dev.deftu.resowolution.render

import dev.deftu.resowolution.compat.IrisCompat
import dev.deftu.resowolution.ResOwOlution
import dev.deftu.resowolution.config.ResOwOlutionConfig
import dev.deftu.resowolution.gui.CompareScreen
import dev.deftu.resowolution.temporal.UpscalerMode
import net.minecraft.client.Minecraft
import org.polyfrost.oneconfig.api.event.v1.eventHandler
import org.polyfrost.oneconfig.api.event.v1.events.WorldEvent
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindHelper

//? if >=1.21 {
import com.mojang.blaze3d.pipeline.RenderTarget
//?} else {
/*import dev.deftu.resowolution.compat.CeraCompat
import java.util.function.Supplier
import net.minecraft.client.render.pipeline.RenderTarget
*///?}

object CompareView {
    const val STRETCHED = "resowolution.compare.stretched"
    const val UPSCALED = "resowolution.compare.upscaled"
    const val NATIVE = "resowolution.compare.native"
    const val CAPTURING = "resowolution.compare.capturing"
    const val NOTHING_TO_COMPARE = "resowolution.compare.nothing_to_compare"
    const val NO_SHADER_PACKS = "resowolution.compare.no_shader_packs"
    const val SNAPSHOT_FAILED = "resowolution.compare.snapshot_failed"
    const val SNAPSHOT_HINT = "resowolution.compare.snapshot_hint"

    private const val NATIVE_FRAMES = 3
    private const val SETTLE_FRAMES = 30
    private const val MAX_WAIT_FRAMES = 600
    private const val MESSAGE_NANOS = 3_000_000_000L

    @JvmField
    val STRETCH = UpscalePass.upscale(ScaleFilter.BILINEAR.ordinal, linearSampling = true)

    private val sequence = SnapshotSequence(NATIVE_FRAMES, SETTLE_FRAMES, MAX_WAIT_FRAMES)
    private var nativeFrame: RenderTarget? = null
    private var upscaledFrame: RenderTarget? = null
    //? if >=1.21 {
    private val openScreen = Runnable { setScreen(CompareScreen()) }
    //?} else {
    /*private val openScreen = Supplier { setScreen(CompareScreen()) }
    *///?}

    private var live = false
    private var active = false
    private var upscaledThisFrame = false
    private var messageSince = 0L

    @JvmStatic
    var overlayVisible = false
        private set

    var message: String? = null
        private set

    private var liveDrawn = false

    var snapshotFraction = CompareDivider.MIDDLE

    val phase: SnapshotPhase
        get() = sequence.phase

    val isLive: Boolean
        get() = live && sequence.phase == SnapshotPhase.IDLE

    fun init() {
        // Minecraft's Controls screen translates keybind names, so these are keys.
        KeybindHelper.builder().name("resowolution.key.compare_live").category(ResOwOlution.NAME).action(Runnable { toggleLive() }).register()
        KeybindHelper.builder().name("resowolution.key.compare_snapshot").category(ResOwOlution.NAME).action(Runnable { requestSnapshot() }).register()
        eventHandler { _: WorldEvent.Unload -> cancel() }
    }

    fun toggleLive() {
        live = !live
        if (!live && sequence.phase == SnapshotPhase.IDLE) releaseFrames()
        refresh()
    }

    fun requestSnapshot() {
        if (sequence.phase != SnapshotPhase.IDLE) return
        if (isShaderPackActive()) return show(NO_SHADER_PACKS)
        if (!upscalingOn()) return show(NOTHING_TO_COMPARE)
        sequence.start()
        ResOwOlutionConfig.nativeCapture = true
        refresh()
    }

    @JvmStatic
    fun afterUpscale(scaled: RenderTarget, main: RenderTarget) {
        if (!active) return
        upscaledThisFrame = true
        if (!isLive) return
        UpscaleBackend.drawSplit(scaled, null, main, CompareDivider.splitPixel(CompareDivider.MIDDLE, main.width))
        liveDrawn = true
    }

    @JvmStatic
    fun endWorld(main: RenderTarget) {
        if (!active) return
        val upscaled = upscaledThisFrame
        upscaledThisFrame = false
        when (sequence.onFrame(upscaled)) {
            SnapshotStep.CAPTURE_NATIVE -> {
                nativeFrame = capture(main, nativeFrame)
                ResOwOlutionConfig.nativeCapture = false
            }
            SnapshotStep.CAPTURE_UPSCALED -> {
                upscaledFrame = capture(main, upscaledFrame)
                openScreenLater()
            }
            SnapshotStep.GIVE_UP -> {
                ResOwOlutionConfig.nativeCapture = false
                releaseFrames()
                show(SNAPSHOT_FAILED)
            }
            SnapshotStep.NONE -> {}
        }

        if (sequence.phase != SnapshotPhase.SHOW) return
        val native = nativeFrame ?: return
        val upscaledTarget = upscaledFrame ?: return
        UpscaleBackend.drawSplit(native, upscaledTarget, main, CompareDivider.splitPixel(snapshotFraction, main.width))
        rebind(main)
    }

    fun consumeLiveDrawn(): Boolean {
        val drawn = liveDrawn
        liveDrawn = false
        return drawn
    }

    fun messageExpired(now: Long): Boolean {
        if (message == null) return true
        if (now - messageSince < MESSAGE_NANOS) return false
        message = null
        refresh()
        return true
    }

    fun closeSnapshot() {
        if (sequence.phase == SnapshotPhase.IDLE) return
        if (sequence.isCapturing) ResOwOlutionConfig.nativeCapture = false
        sequence.close()
        snapshotFraction = CompareDivider.MIDDLE
        releaseFrames()
        refresh()
    }

    private fun cancel() {
        live = false
        closeSnapshot()
        refresh()
    }

    private fun show(key: String) {
        message = key
        messageSince = System.nanoTime()
        refresh()
    }

    private fun refresh() {
        active = live || sequence.phase != SnapshotPhase.IDLE
        overlayVisible = active || message != null
        if (!live) liveDrawn = false
    }

    private fun capture(main: RenderTarget, existing: RenderTarget?): RenderTarget {
        val reusable = existing != null && existing.width == main.width && existing.height == main.height
        if (!reusable) existing?.destroyBuffers()
        val target = if (reusable) existing!! else RenderTargets.createColor(main.width, main.height)
        if (!RenderTargets.copyColor(main, target)) UpscaleBackend.drawSplit(main, null, target, target.width)
        rebind(main)
        return target
    }

    private fun releaseFrames() {
        nativeFrame?.destroyBuffers()
        nativeFrame = null
        upscaledFrame?.destroyBuffers()
        upscaledFrame = null
        //? if >=1.21.11 {
        GpuUpscaler.releaseCompare()
        //?}
    }

    private fun rebind(main: RenderTarget) {
        //? if <1.21.11 {
        /*main.bindWrite(true)
        *///?}
    }

    private fun upscalingOn(): Boolean {
        val config = ResOwOlutionConfig.snapshot
        return RenderTargets.canScale() && config.enabled && (config.renderScale != 100f || config.dynamicResolution || config.upscaler != UpscalerMode.SPATIAL)
    }

    private fun isShaderPackActive(): Boolean {
        //? if >=1.21 {
        return IrisCompat.isShaderPackInUse
        //?} else {
        /*return IrisCompat.isShaderPackInUse || CeraCompat.isEngineActive
        *///?}
    }

    private fun openScreenLater() {
        //? if >=1.21 {
        Minecraft.getInstance().execute(openScreen)
        //?} else {
        /*Minecraft.getInstance().submit(openScreen)
        *///?}
    }

    private fun setScreen(screen: CompareScreen) {
        val minecraft = Minecraft.getInstance()
        //? if >=26.2 {
        minecraft.gui.setScreen(screen)
        //?} else if >=1.21 {
        /*minecraft.setScreen(screen)
        *///?} else {
        /*minecraft.openScreen(screen)
        *///?}
    }
}
