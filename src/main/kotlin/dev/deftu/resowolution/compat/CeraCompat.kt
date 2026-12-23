package dev.deftu.resowolution.compat

//? if <1.21 {
/*import com.ventooth.swansong.gl.GLFramebuffer
import dev.deftu.resowolution.ResOwOlution
import dev.deftu.resowolution.compat.iris.PackSources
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
import dev.deftu.resowolution.temporal.VulkanAccess
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future
import com.mojang.blaze3d.pipeline.RenderTarget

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
    private var temporalFrame = false
    private var handMask: HandMask? = null
    private var handMaskWith = 0
    private var handMaskWithout = 0

    @JvmStatic
    val wantsOverrides: Boolean
        get() {
            val config = ResOwOlutionConfig.snapshot
            if (!config.enabled) return false
            return config.upscaler == UpscalerMode.TAAU || (config.upscaler != UpscalerMode.SPATIAL && VulkanAccess.isVulkan)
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
    fun onOptionsParsed(loader: Any, mainPack: Boolean): Set<String> {
        val resolved = try {
            val programs = programs(loader as ShaderLoaderAccessor)
            val options = defines(programs)
            CeraPackOptions.resolve(options.map { it.info }, sources(programs), wantsOverrides).also { resolved ->
                for (option in options) {
                    resolved.assignments[option.info.name]?.let(option::select)
                }
            }
        } catch (e: RuntimeException) {
            ResOwOlution.LOGGER.warn("Couldn't read the shader pack options from Cera, so ResOwOlution TAA stays off with this pack", e)
            if (mainPack) resolution = null
            return emptySet()
        }

        if (mainPack) {
            resolution = resolved
            reloadGate.reset()
        }

        return resolved.overrides.skippedPrograms
    }

    private fun programs(loader: ShaderLoaderAccessor): List<ProgramStage1Accessor> =
        loader.`resowolution$getStage1`()?.filterIsInstance<ProgramStage1Accessor>() ?: emptyList()

    private fun sources(programs: List<ProgramStage1Accessor>): PackSources {
        val used = HashMap<String, MutableSet<String>>()
        val files = HashMap<String, MutableList<String>>()
        for (program in programs) {
            val includes = used.getOrPut(program.`resowolution$getPath`(), ::HashSet)
            for (stage in arrayOf<Any?>(program.`resowolution$getVert`(), program.`resowolution$getGeom`(), program.`resowolution$getFrag`())) {
                val accessor = stage as? PreprocessorStage1SuspendAccessor ?: continue
                // Index 0 is Cera's own code and index 1 is the program's file.
                val paths = accessor.`resowolution$getMeta`().fileNameIndices
                includes += paths.drop(2)
                val unread = paths.filterTo(HashSet()) { it !in files }
                for (line in accessor.`resowolution$getRawCode`()) {
                    val path = paths[line.file()]
                    if (path in unread) files.getOrPut(path, ::ArrayList) += line.text()
                }
            }
        }

        return PackSources(used, files)
    }

    private fun defines(programs: List<ProgramStage1Accessor>): List<CeraOption> {
        val result = ArrayList<CeraOption>()
        for (program in programs) {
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
        val packTaa = if (finalFailed) PackTaaState.PACK_TAA else packTaaState()
        val width = (main.width * quality).toInt()
        val height = (main.height * quality).toInt()
        val config = ResOwOlutionConfig.snapshot
        temporalFrame = TemporalUpscaler.beginFrame(width, height, main.width, main.height, width != main.width || height != main.height, packTaa, config.nativeAa)
        if (TemporalUpscaler.keepsFullScalePath(config.enabled, config.upscaler, packTaa, config.nativeAa)) {
            TaauUpscaler.beginFrame(width, height, main.width, main.height)
        } else {
            TaauUpscaler.deactivate()
        }

        return true
    }

    @JvmStatic
    fun beginFinal(engine: Any) {
        redirected = null
        if (!TaauUpscaler.isActive && !temporalFrame) return
        try {
            val buffers = (engine as ShaderEngineAccessor).`resowolution$getBuffers`() ?: return
            val framebuffer = CeraSurfaces.mcFramebuffer(engine)?.`resowolution$getFramebuffer`() ?: return
            val depth = CeraSurfaces.depthTex0(buffers)
            val target = finalTarget(depth.`resowolution$getWidth`(), depth.`resowolution$getHeight`())
            redirectedFrom = framebuffer.glName
            framebuffer.glName = target.frameBufferId
            redirected = framebuffer
            target.bindWrite(true)
        } catch (e: RuntimeException) {
            disableFinal(e)
        } catch (e: LinkageError) {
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
            val withHand = CeraSurfaces.depthTex1(buffers).`resowolution$getTexture`().glName
            val withoutHand = CeraSurfaces.depthTex2(buffers).`resowolution$getTexture`().glName
            val depth = CeraSurfaces.depthTex0(buffers).`resowolution$getTexture`().glName
            val handMask = handMask(withHand, withoutHand)
            val drawn = if (temporalFrame) {
                TemporalUpscaler.evaluate(target, main, handMask, depth = depth)
            } else {
                TaauUpscaler.drawFrom(target, depth, handMask, main)
            }
            if (drawn) {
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

    private fun disableFinal(e: Throwable) {
        ResOwOlution.LOGGER.error("Couldn't run ResOwOlution TAA after the Cera shader pack, so it stays off until the game restarts", e)
        finalFailed = true
        TaauUpscaler.deactivate()
    }
}
*///?}
