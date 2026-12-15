package dev.deftu.resowolution.temporal

import dev.deftu.resowolution.ResOwOlution
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.util.Locale

object NativeBridge {
    const val PROVIDER_FSR = 0
    const val PROVIDER_DLSS = 1
    const val PROVIDER_XESS = 2

    const val FLAG_DEPTH_INVERTED = 2
    const val FLAG_AUTO_EXPOSURE = 4

    fun providerBit(provider: Int): Int = 1 shl provider

    const val VERSION = 5
    const val TIMING_COUNT = 3

    const val IMAGE_COLOR = 0
    const val IMAGE_DEPTH = 1
    const val IMAGE_OUTPUT = 2
    const val IMAGE_MOTION = 3
    const val IMAGE_OPAQUE_DEPTH = 4
    const val IMAGE_HAND_DEPTH = 5
    const val IMAGE_NO_HAND_DEPTH = 6
    const val IMAGE_OBJECT_MOTION = 7
    const val IMAGE_COUNT = 8
    const val PARAM_COUNT = 39

    fun imageHandles(): LongArray = LongArray(IMAGE_COUNT * 2)

    fun imageInfo(): IntArray = IntArray(IMAGE_COUNT * 4)

    fun putImage(images: LongArray, imageInfo: IntArray, slot: Int, image: Long, view: Long, format: Int, width: Int, height: Int, layout: Int) {
        images[slot * 2] = image
        images[slot * 2 + 1] = view
        val info = slot * 4
        imageInfo[info] = format
        imageInfo[info + 1] = width
        imageInfo[info + 2] = height
        imageInfo[info + 3] = layout
    }

    fun clearImage(images: LongArray, imageInfo: IntArray, slot: Int) {
        putImage(images, imageInfo, slot, 0L, 0L, 0, 0, 0, 0)
    }

    const val LIBRARY_NAME = "resowolution_native"
    const val INDEX_FILE = "index.txt"

    @Volatile
    private var loadAttempted = false

    @Volatile
    var isLoaded: Boolean = false
        private set

    // Blocks on file extraction: call only from TemporalRuntime's background probe.
    @Synchronized
    internal fun load(): Boolean {
        if (loadAttempted) {
            return isLoaded
        }

        loadAttempted = true
        isLoaded = try {
            loadLibrary()
        } catch (t: Throwable) {
            ResOwOlution.LOGGER.error("Couldn't load the native upscaler library", t)
            false
        }

        return isLoaded
    }

    private fun loadLibrary(): Boolean {
        val osName = System.getProperty("os.name").orEmpty()
        val osArch = System.getProperty("os.arch").orEmpty()
        val platform = platformId(osName, osArch)
        if (platform == null) {
            ResOwOlution.LOGGER.warn("Temporal upscaling has no native library for {} ({})", osName, osArch)
            return false
        }

        val libraryFile = libraryFileName(platform)
        if (javaClass.getResource(resourcePath(platform, libraryFile)) == null) {
            ResOwOlution.LOGGER.warn("Temporal upscaling has no native library for {}", platform)
            return false
        }

        val tempRoot = Paths.get(System.getProperty("java.io.tmpdir"), "resowolution-natives-${System.getProperty("user.name").orEmpty()}")
        val dir = cacheDir(tempRoot, ResOwOlution.VERSION, platform)
        Files.createDirectories(dir)

        val index = javaClass.getResourceAsStream(resourcePath(platform, INDEX_FILE))
            ?.use { String(it.readBytes(), Charsets.UTF_8) }
            .orEmpty()
        for (runtime in parseIndex(index, libraryFile)) {
            extract(platform, runtime, dir)
        }

        val library = extract(platform, libraryFile, dir)
        System.load(library.toAbsolutePath().toString())

        val version = version()
        if (version != VERSION) {
            ResOwOlution.LOGGER.error("The native upscaler library in {} is v{} but this version of ResOwOlution needs v{}", dir, version, VERSION)
            return false
        }

        ResOwOlution.LOGGER.info("Loaded native upscaler library v{} from {}", version, dir)
        return true
    }

    private fun extract(platform: String, fileName: String, dir: Path): Path {
        val target = dir.resolve(fileName)
        val path = resourcePath(platform, fileName)
        val bytes = javaClass.getResourceAsStream(path)?.use { it.readBytes() }
            ?: throw IOException("Missing native resource $path")
        if (isExtracted(target, bytes)) {
            return target
        }

        val temp = Files.createTempFile(dir, "$fileName.", ".tmp")
        try {
            Files.write(temp, bytes)
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(temp)
        }

        return target
    }

    internal fun isExtracted(target: Path, bytes: ByteArray): Boolean =
        Files.isRegularFile(target) && Files.size(target) == bytes.size.toLong() && Files.readAllBytes(target).contentEquals(bytes)

    internal fun platformId(osName: String, osArch: String): String? {
        val os = osName.lowercase(Locale.ROOT)
        val osId = when {
            os.startsWith("windows") -> "windows"
            os.startsWith("linux") -> "linux"
            else -> return null
        }

        val archId = when (osArch.lowercase(Locale.ROOT)) {
            "amd64", "x86_64", "x64" -> "x64"
            "aarch64", "arm64" -> "arm64"
            else -> return null
        }

        return "$osId-$archId"
    }

    internal fun libraryFileName(platform: String): String {
        return if (platform.startsWith("windows")) "$LIBRARY_NAME.dll" else "lib$LIBRARY_NAME.so"
    }

    internal fun resourcePath(platform: String, fileName: String): String {
        return "/natives/$platform/$fileName"
    }

    internal fun cacheDir(root: Path, version: String, platform: String): Path {
        return root.resolve(version.replace(UNSAFE_FILE_CHARS, "_")).resolve(platform)
    }

    internal fun parseIndex(text: String, libraryFileName: String): List<String> {
        return text.lineSequence()
            .map(String::trim)
            .filter { it.isNotEmpty() && it != libraryFileName }
            .filter { '/' !in it && '\\' !in it && it != "." && it != ".." }
            .toList()
    }

    private val UNSAFE_FILE_CHARS = Regex("[^A-Za-z0-9._+-]")

    @JvmStatic
    external fun version(): Int

    @JvmStatic
    external fun lastError(): String

    @JvmStatic
    external fun createContext(
        provider: Int,
        instance: Long,
        physicalDevice: Long,
        device: Long,
        getInstanceProcAddr: Long,
        getDeviceProcAddr: Long,
        maxRenderWidth: Int,
        maxRenderHeight: Int,
        displayWidth: Int,
        displayHeight: Int,
        flags: Int,
        variant: Int,
    ): Long

    @JvmStatic
    external fun destroyContext(context: Long)

    @JvmStatic
    external fun waitIdle(device: Long, getDeviceProcAddr: Long)

    @JvmStatic
    external fun evaluate(context: Long, commandBuffer: Long, images: LongArray, imageInfo: IntArray, params: FloatArray, reset: Boolean): Int

    // [out] gets smoothed GPU ms in this order: preparation passes, upscaler, copy back.
    @JvmStatic
    external fun timings(context: Long, out: FloatArray): Boolean

    @JvmStatic
    external fun providerVersion(context: Long): String?

    @JvmStatic
    external fun setRuntimeDirectory(path: String)

    @JvmStatic
    external fun requiredInstanceExtensions(providerMask: Int): Array<String>?

    @JvmStatic
    external fun patchDeviceCreateInfo(providerMask: Int, instance: Long, physicalDevice: Long, getInstanceProcAddr: Long, createInfo: Long): Long
}
