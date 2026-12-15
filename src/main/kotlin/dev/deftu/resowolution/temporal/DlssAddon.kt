package dev.deftu.resowolution.temporal

import dev.deftu.resowolution.ResOwOlution
import net.fabricmc.loader.api.FabricLoader
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

object DlssAddon {
    const val MOD_ID = "resowolution-dlss"
    const val LIBRARY = "resowolution_dlss.dll"
    private const val BUNDLED_PATH = "natives/windows-x64/$LIBRARY"

    val installed: Boolean by lazy { FabricLoader.getInstance().isModLoaded(MOD_ID) }

    @Volatile
    private var extracted: Boolean? = null

    // Native code can only load the add-on from a real file. Must run before anything loads it.
    fun extract(directory: Path): Boolean {
        extracted?.let { return it }
        return extractOnce(directory)
    }

    @Synchronized
    private fun extractOnce(directory: Path): Boolean {
        extracted?.let { return it }

        val result = installed && try {
            val source = FabricLoader.getInstance().getModContainer(MOD_ID).flatMap { it.findPath(BUNDLED_PATH) }.orElse(null)
            if (source == null) {
                ResOwOlution.LOGGER.error("The DLSS add-on is installed but has no {}", BUNDLED_PATH)
                false
            } else {
                mirror(source, directory.resolve(LIBRARY))
                true
            }
        } catch (e: IOException) {
            ResOwOlution.LOGGER.error("Couldn't copy the DLSS add-on library into {}", directory, e)
            false
        }

        extracted = result
        return result
    }

    internal fun mirror(source: Path, target: Path) {
        if (Files.isRegularFile(target) && Files.mismatch(source, target) == -1L) {
            return
        }

        Files.createDirectories(target.parent)
        val partial = target.resolveSibling("${target.fileName}.part")
        Files.copy(source, partial, StandardCopyOption.REPLACE_EXISTING)
        try {
            Files.move(partial, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(partial, target, StandardCopyOption.REPLACE_EXISTING)
        }
    }
}
