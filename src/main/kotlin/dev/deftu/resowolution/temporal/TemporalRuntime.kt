package dev.deftu.resowolution.temporal

import dev.deftu.resowolution.ResOwOlution
import net.fabricmc.loader.api.FabricLoader
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.atomic.AtomicBoolean

object TemporalRuntime {
    private const val UNRESOLVED = -1

    @Volatile
    private var cachedMask = UNRESOLVED

    private val preloaded = AtomicBoolean()

    val runtimesDirectory: Path
        get() = FabricLoader.getInstance().gameDir.resolve(ResOwOlution.ID).resolve("runtimes")

    val isResolved: Boolean
        get() = cachedMask != UNRESOLVED

    fun preload() {
        if (!preloaded.compareAndSet(false, true)) {
            return
        }

        Thread(::enabledProviderMask, "ResOwOlution Runtime Probe").apply { isDaemon = true }.start()
    }

    @JvmStatic
    fun resolvedProviderMask(): Int {
        val cached = cachedMask
        return if (cached != UNRESOLVED) cached else 0
    }

    // Blocks until the probe finishes. Only for code that must know before the game goes on, like Vulkan setup.
    @JvmStatic
    fun enabledProviderMask(): Int {
        val cached = cachedMask
        return if (cached != UNRESOLVED) cached else resolveProviderMask()
    }

    @Synchronized
    private fun resolveProviderMask(): Int {
        if (cachedMask != UNRESOLVED) {
            return cachedMask
        }

        val mask = try {
            val root = runtimesDirectory
            val dlssAddon = DlssAddon.extract(root.resolve(RuntimeDownloader.SPECS.getValue(NativeBridge.PROVIDER_DLSS).directory))
            val installed = installedProviderMask(root, dlssAddon, RuntimeDownloader.builtInMask)
            val loaded = (installed != 0 || RuntimeDownloader.platformSupported) && NativeBridge.load()
            if (installed != 0 && loaded) {
                NativeBridge.setRuntimeDirectory(root.toAbsolutePath().toString())
                installed
            } else {
                0
            }
        } catch (t: Throwable) {
            ResOwOlution.LOGGER.error("Couldn't check the installed upscaler runtimes", t)
            0
        }

        cachedMask = mask
        return mask
    }

    internal fun installedProviderMask(root: Path, dlssAddon: Boolean, builtInMask: Int = 0): Int {
        var mask = builtInMask
        for ((provider, spec) in RuntimeDownloader.SPECS) {
            // Files left behind by an uninstalled add-on must not turn DLSS back on.
            if (provider == NativeBridge.PROVIDER_DLSS && !dlssAddon) {
                continue
            }

            if (hasFiles(root.resolve(spec.directory), spec.requiredFileNames)) {
                mask = mask or NativeBridge.providerBit(provider)
            }
        }

        return mask
    }

    private fun hasFiles(dir: Path, names: List<String>): Boolean {
        return names.all { name -> Files.isRegularFile(dir.resolve(name)) }
    }
}
