package dev.deftu.resowolution.temporal

import dev.deftu.resowolution.ResOwOlution
import dev.deftu.resowolution.util.Translations
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.Collections
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.zip.ZipInputStream

internal class RuntimeDownloadException(message: String, cause: Throwable? = null) : Exception(message, cause)

internal class RuntimeInstaller(
    private val root: Path,
    private val specs: Map<Int, RuntimeSpec>,
) {
    private class Snapshot(val states: Map<Int, RuntimeState>, val errors: Map<Int, String>)

    private val lock = Any()
    private val requested = mutableSetOf<Int>()
    private val verified: MutableSet<Path> = Collections.synchronizedSet(mutableSetOf())

    private val executor: ExecutorService by lazy {
        Executors.newSingleThreadExecutor { task ->
            Thread(task, "ResOwOlution Runtime Downloader").apply { isDaemon = true }
        }
    }

    @Volatile
    private var snapshot = Snapshot(emptyMap(), emptyMap())

    fun state(provider: Int): RuntimeState {
        val spec = specs[provider] ?: return RuntimeState.MISSING
        if (RuntimeDownloader.isBuiltIn(provider)) return RuntimeState.READY
        snapshot.states[provider]?.let { return it }

        synchronized(lock) {
            snapshot.states[provider]?.let { return it }
            if (!RuntimeDownloader.downloadsSupported) {
                return fail(provider, Translations.get("resowolution.runtime.error.unsupported_platform"))
            }

            publish(provider, RuntimeState.DOWNLOADING, null)
        }

        executor.execute { install(provider, spec) }
        return snapshot.states.getValue(provider)
    }

    fun lastError(provider: Int): String? {
        state(provider)
        return snapshot.errors[provider]
    }

    fun request(provider: Int) {
        val spec = specs[provider] ?: return
        if (RuntimeDownloader.isBuiltIn(provider)) return
        synchronized(lock) {
            requested.add(provider)
            when (snapshot.states[provider]) {
                RuntimeState.DOWNLOADING, RuntimeState.READY -> return
                else -> Unit
            }

            if (!RuntimeDownloader.downloadsSupported) {
                fail(provider, Translations.get("resowolution.runtime.error.unsupported_platform"))
                return
            }

            publish(provider, RuntimeState.DOWNLOADING, null)
        }

        executor.execute { install(provider, spec) }
    }

    private fun publish(provider: Int, state: RuntimeState, error: String?) {
        val current = snapshot
        val errors = if (error == null) current.errors - provider else current.errors + (provider to error)
        snapshot = Snapshot(current.states + (provider to state), errors)
    }

    private fun fail(provider: Int, message: String): RuntimeState {
        publish(provider, RuntimeState.FAILED, message)
        return RuntimeState.FAILED
    }

    private fun finish(provider: Int, state: RuntimeState, error: String?) {
        synchronized(lock) { publish(provider, state, error) }
    }

    private fun install(provider: Int, spec: RuntimeSpec) {
        try {
            val dir = root.resolve(spec.directory)
            if (spec.addon != null && !DlssAddon.extract(dir)) {
                finish(provider, RuntimeState.FAILED, Translations.get("resowolution.runtime.error.addon_needed", spec.displayName))
                return
            }

            for (source in spec.sources) {
                if (source.files.all { isVerified(dir.resolve(it.name), it) }) {
                    continue
                }

                if (synchronized(lock) { provider !in requested }) {
                    finish(provider, RuntimeState.MISSING, null)
                    return
                }

                Files.createDirectories(dir)
                ResOwOlution.LOGGER.info("Downloading the {} runtime from {}", spec.displayName, source.url)
                when (source) {
                    is RuntimeSource.Direct -> installDirect(spec, dir, source)
                    is RuntimeSource.Archive -> installArchive(spec, dir, source)
                }
            }

            ResOwOlution.LOGGER.info("The {} runtime is ready", spec.displayName)
            finish(provider, RuntimeState.READY, null)
        } catch (e: RuntimeDownloadException) {
            ResOwOlution.LOGGER.warn("Couldn't install the {} runtime: {}", spec.displayName, e.message, e.cause)
            finish(provider, RuntimeState.FAILED, e.message)
        } catch (e: Exception) {
            ResOwOlution.LOGGER.error("Couldn't install the {} runtime", spec.displayName, e)
            finish(provider, RuntimeState.FAILED, Translations.get("resowolution.runtime.error.save_failed", spec.displayName))
        }
    }

    private fun isVerified(path: Path, file: RuntimeFile): Boolean {
        if (path in verified) {
            return Files.isRegularFile(path)
        }

        if (!matches(path, file)) {
            return false
        }

        verified.add(path)
        return true
    }

    private fun download(spec: RuntimeSpec, url: String, target: Path) {
        try {
            fetch(url, target)
        } catch (e: IOException) {
            throw RuntimeDownloadException(Translations.get("resowolution.runtime.error.download_failed", spec.displayName), e)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            throw RuntimeDownloadException(Translations.get("resowolution.runtime.error.interrupted", spec.displayName), e)
        }
    }

    private fun mismatch(spec: RuntimeSpec) =
        RuntimeDownloadException(Translations.get("resowolution.runtime.error.mismatch", spec.displayName))

    private fun installDirect(spec: RuntimeSpec, dir: Path, source: RuntimeSource.Direct) {
        val part = dir.resolve(source.file.name + PART_SUFFIX)
        try {
            download(spec, source.url, part)
            if (!matches(part, source.file)) {
                throw mismatch(spec)
            }

            moveIntoPlace(part, dir.resolve(source.file.name))
        } finally {
            Files.deleteIfExists(part)
        }
    }

    private fun installArchive(spec: RuntimeSpec, dir: Path, source: RuntimeSource.Archive) {
        val archive = dir.resolve(source.url.substringAfterLast('/') + PART_SUFFIX)
        val parts = mutableMapOf<RuntimeFile, Path>()
        try {
            download(spec, source.url, archive)
            if (!matches(archive, RuntimeFile(archive.fileName.toString(), source.size, source.sha256))) {
                throw mismatch(spec)
            }

            ZipInputStream(Files.newInputStream(archive).buffered()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val name = entryName(spec, entry.name)
                    val file = source.entries[name] ?: continue
                    if (entry.isDirectory) {
                        continue
                    }

                    val part = dir.resolve(file.name + PART_SUFFIX)
                    parts[file] = part
                    Files.copy(zip, part, StandardCopyOption.REPLACE_EXISTING)
                }
            }

            for (file in source.entries.values) {
                val part = parts[file]
                    ?: throw RuntimeDownloadException(Translations.get("resowolution.runtime.error.missing_files", spec.displayName))
                if (!matches(part, file)) {
                    throw mismatch(spec)
                }
            }

            for ((file, part) in parts) {
                moveIntoPlace(part, dir.resolve(file.name))
            }
        } finally {
            parts.values.forEach(Files::deleteIfExists)
            Files.deleteIfExists(archive)
        }
    }

    private fun entryName(spec: RuntimeSpec, raw: String): String {
        val name = raw.replace('\\', '/')
        if (name.startsWith("/") || name.contains(':') || name.split('/').any { it == ".." }) {
            throw RuntimeDownloadException(Translations.get("resowolution.runtime.error.unsafe_path", spec.displayName))
        }

        return name
    }

    private fun moveIntoPlace(part: Path, target: Path) {
        try {
            Files.move(part, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(part, target, StandardCopyOption.REPLACE_EXISTING)
        }

        verified.add(target)
    }

    private fun fetch(url: String, target: Path) {
        val connection = URI.create(url).toURL().openConnection() as HttpURLConnection
        try {
            connection.instanceFollowRedirects = true
            connection.connectTimeout = 30_000
            connection.readTimeout = 60_000
            connection.setRequestProperty("User-Agent", "ResOwOlution/${ResOwOlution.VERSION}")
            if (connection.responseCode != 200) {
                throw IOException("HTTP ${connection.responseCode} from $url")
            }

            connection.inputStream.use { body -> Files.copy(body, target, StandardCopyOption.REPLACE_EXISTING) }
        } finally {
            connection.disconnect()
        }
    }

    private fun matches(path: Path, file: RuntimeFile): Boolean {
        if (!Files.isRegularFile(path) || Files.size(path) != file.size) {
            return false
        }

        val digest = MessageDigest.getInstance("SHA-256")
        Files.newInputStream(path).use { input ->
            val buffer = ByteArray(1 shl 16)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) {
                    break
                }

                digest.update(buffer, 0, read)
            }
        }

        val hash = digest.digest().joinToString("") { "%02x".format(it) }
        return hash.equals(file.sha256, ignoreCase = true)
    }

    private companion object {
        const val PART_SUFFIX = ".part"
    }
}
