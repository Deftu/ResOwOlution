package dev.deftu.resowolution.compat.iris

class PackOptionSet(val booleans: Set<String>, val strings: Map<String, List<String>>) {
    fun offValue(name: String, stringValue: String): String? = when {
        name in booleans -> "false"
        strings[name]?.contains(stringValue) == true -> stringValue
        else -> null
    }

    fun hasTaaLookingOption(): Boolean =
        booleans.any(::looksLikeTaa) || strings.keys.any(::looksLikeTaa)

    private fun looksLikeTaa(name: String) = name.contains("taa", ignoreCase = true)
}
