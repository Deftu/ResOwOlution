package dev.deftu.resowolution.compat

//? if <1.21 {
/*import com.ventooth.swansong.gl.GLFramebuffer
import dev.deftu.resowolution.ResOwOlution
import dev.deftu.resowolution.config.ResOwOlutionConfig
import dev.deftu.resowolution.mixin.legacy.cera.PreprocessorStage1SuspendAccessor
import dev.deftu.resowolution.mixin.legacy.cera.ProgramStage1Accessor
import dev.deftu.resowolution.mixin.legacy.cera.ShaderEngineAccessor
import dev.deftu.resowolution.mixin.legacy.cera.ShaderLoaderAccessor
import dev.deftu.resowolution.render.GlUpscaler
import dev.deftu.resowolution.render.HandMask
import dev.deftu.resowolution.render.RenderTargets
import dev.deftu.resowolution.render.TaauUpscaler
import dev.deftu.resowolution.render.UpscaleChain
import dev.deftu.resowolution.render.WorldScaler
import dev.deftu.resowolution.temporal.TemporalUpscaler
import dev.deftu.resowolution.temporal.UpscalerMode
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future
import net.minecraft.client.render.pipeline.RenderTarget

object CeraCompat {
    private val reloadGate = CeraReloadGate()

    @Volatile
    private var resolution: CeraPackResolution? = null

    private val optionsWriter: ExecutorService by lazy {
        Executors.newSingleThreadExecutor { task ->
            Thread(task, "ResOwOlution Cera Options").apply { isDaemon = true }
        }
    }

    private var pendingRestore: Future<*>? = null

    private var engineActive = false
    private var frameActive = false
    private var quality = 1.0
    private var finalTarget: RenderTarget? = null
    private var redirected: GLFramebuffer? = null
    private var redirectedFrom = 0
    private var finalFailed = false
    private var handMask: HandMask? = null
    private var handMaskWith = 0
    private var handMaskWithout = 0

    private val wantsOverrides: Boolean
        get() {
            val config = ResOwOlutionConfig.snapshot
            return config.enabled && config.upscaler == UpscalerMode.TAAU
        }

    val isEngineActive: Boolean
        get() = engineActive

    @JvmStatic
    fun packTaaState(): PackTaaState {
        if (!engineActive) return PackTaaState.NO_PACK
        return resolution?.overrides?.state ?: PackTaaState.PACK_TAA
    }

    @JvmStatic
    fun renderQuality(original: Double): Double = (original * WorldScaler.scale).also { quality = it }

    @JvmStatic
    fun onBeginRenderAll(initialized: Boolean): Boolean {
        engineActive = initialized
        frameActive = initialized
        return initialized && reloadGate.shouldReload(resolution?.overrides, wantsOverrides)
    }

    @JvmStatic
    fun restoreUserOptions(path: Path?) {
        val applied = resolution ?: return
        if (path == null) return
        pendingRestore = optionsWriter.submit(Runnable { restore(path, applied) })
    }

    @JvmStatic
    fun awaitOptionsRestore() {
        val pending = pendingRestore ?: return
        try {
            pending.get()
        } catch (e: ExecutionException) {
            ResOwOlution.LOGGER.warn("Couldn't restore your shader pack options", e.cause)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            return
        }

        if (pendingRestore === pending) pendingRestore = null
    }

    private fun restore(path: Path, applied: CeraPackResolution) {
        try {
            val saved = if (Files.isRegularFile(path)) Files.readAllLines(path) else emptyList()
            val restored = CeraPackOptions.restoreSavedFile(saved, applied)
            if (restored == saved) return
            if (restored.isEmpty()) {
                Files.deleteIfExists(path)
            } else {
                Files.write(path, restored)
            }
        } catch (e: IOException) {
            ResOwOlution.LOGGER.warn("Couldn't restore your shader pack options in $path", e)
        }
    }

    @JvmStatic
    fun onOptionsParsed(loader: Any, mainPack: Boolean) {
        val resolved = try {
            val options = defines(loader as ShaderLoaderAccessor)
            CeraPackOptions.resolve(options.map { it.info }, wantsOverrides).also { resolved ->
                for (option in options) {
                    resolved.assignments[option.info.name]?.let(option::select)
                }
            }
        } catch (e: RuntimeException) {
            ResOwOlution.LOGGER.warn("Couldn't read the shader pack options from Cera, so ResOwOlution TAA stays off with this pack", e)
            if (mainPack) resolution = null
            return
        }

        if (mainPack) {
            resolution = resolved
            reloadGate.reset()
        }
    }

    private fun defines(loader: ShaderLoaderAccessor): List<CeraOption> {
        val result = ArrayList<CeraOption>()
        val programs = loader.`resowolution$getStage1`() ?: return result
        for (program in programs) {
            if (program !is ProgramStage1Accessor) continue
            addDefines(program.`resowolution$getVert`(), result)
            addDefines(program.`resowolution$getGeom`(), result)
            addDefines(program.`resowolution$getFrag`(), result)
        }

        return result
    }

    private fun addDefines(stage: Any?, result: MutableList<CeraOption>) {
        val meta = (stage as PreprocessorStage1SuspendAccessor?)?.`resowolution$getMeta`() ?: return
        for (define in meta.defines) {
            if (define == null || !define.isConfigurable) continue
            val info = CeraOptionInfo(define.name, define.valueStrings().map { it.toString() }, define.valueIndex, define.isDefaultValue)
            result += CeraOption(define, info)
        }
    }

    @JvmStatic
    fun beginWorld(main: RenderTarget): Boolean {
        if (!frameActive) return false
        frameActive = false
        val packTaa = packTaaState()
        val width = (main.width * quality).toInt()
        val height = (main.height * quality).toInt()
        TemporalUpscaler.beginFrame(width, height, main.width, main.height, width != main.width || height != main.height, packTaa)
        val config = ResOwOlutionConfig.snapshot
        if (!finalFailed && TemporalUpscaler.keepsFullScalePath(config.enabled, config.upscaler, packTaa, config.nativeAa)) {
            TaauUpscaler.beginFrame(width, height, main.width, main.height)
        } else {
            TaauUpscaler.deactivate()
        }

        return true
    }

    @JvmStatic
    fun beginFinal(engine: Any) {
        redirected = null
        if (!TaauUpscaler.isActive) return
        try {
            val accessor = engine as ShaderEngineAccessor
            val depth = accessor.`resowolution$getBuffers`()?.depthTex0 ?: return
            val framebuffer = accessor.`resowolution$getMcFramebuffer`()?.framebuffer ?: return
            val target = finalTarget(depth.width(), depth.height())
            redirectedFrom = framebuffer.glName
            framebuffer.glName = target.frameBufferId
            redirected = framebuffer
            target.bindWrite(true)
        } catch (e: RuntimeException) {
            disableFinal(e)
        }
    }

    @JvmStatic
    fun bindFinalTarget() {
        if (redirected != null) finalTarget?.bindWrite(false)
    }

    @JvmStatic
    fun endFinal(engine: Any) {
        val framebuffer = redirected ?: return
        redirected = null
        val target = finalTarget ?: return
        val main = RenderTargets.mainRenderTarget()
        try {
            framebuffer.glName = redirectedFrom
            val buffers = (engine as ShaderEngineAccessor).`resowolution$getBuffers`()
            val handMask = handMask(buffers.depthTex1.glName(), buffers.depthTex2.glName())
            if (TaauUpscaler.drawFrom(target, buffers.depthTex0.glName(), handMask, main)) {
                main.bindWrite(true)
                return
            }
        } catch (e: RuntimeException) {
            disableFinal(e)
        }

        val config = ResOwOlutionConfig.snapshot
        GlUpscaler.draw(target, main, UpscaleChain.build(config.filter, config.sharpness, true), config.sharpness)
        main.bindWrite(true)
    }

    private fun handMask(with: Int, without: Int): HandMask {
        val cached = handMask
        if (cached != null && handMaskWith == with && handMaskWithout == without) return cached
        handMaskWith = with
        handMaskWithout = without
        return HandMask(with, without).also { handMask = it }
    }

    private fun finalTarget(width: Int, height: Int): RenderTarget {
        val existing = finalTarget
        if (existing == null) {
            return RenderTargets.create(width, height).also { finalTarget = it }
        }

        if (existing.width != width || existing.height != height) {
            RenderTargets.resize(existing, width, height)
        }

        return existing
    }

    private fun disableFinal(e: Exception) {
        ResOwOlution.LOGGER.error("Couldn't run ResOwOlution TAA after the Cera shader pack, so it stays off until the game restarts", e)
        finalFailed = true
        TaauUpscaler.deactivate()
    }
}
*///?}
