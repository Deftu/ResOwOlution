package dev.deftu.resowolution.temporal

internal sealed interface RuntimeSource {
    val url: String
    val files: Collection<RuntimeFile>

    data class Direct(override val url: String, val file: RuntimeFile) : RuntimeSource {
        override val files: Collection<RuntimeFile>
            get() = listOf(file)
    }

    data class Archive(
        override val url: String,
        val size: Long,
        val sha256: String,
        val entries: Map<String, RuntimeFile>,
    ) : RuntimeSource {
        override val files: Collection<RuntimeFile>
            get() = entries.values
    }
}
