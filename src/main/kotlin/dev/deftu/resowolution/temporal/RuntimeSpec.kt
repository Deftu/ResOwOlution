package dev.deftu.resowolution.temporal

internal data class RuntimeSpec(
    val directory: String,
    val displayName: String,
    val sources: List<RuntimeSource>,
    val addon: String? = null,
) {
    val files: List<RuntimeFile>
        get() = sources.flatMap(RuntimeSource::files)

    val requiredFileNames: List<String>
        get() = files.filter(RuntimeFile::required).map(RuntimeFile::name) + listOfNotNull(addon)
}
