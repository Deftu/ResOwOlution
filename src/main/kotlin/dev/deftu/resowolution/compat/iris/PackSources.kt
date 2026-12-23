package dev.deftu.resowolution.compat.iris

class PackSources(private val programs: Map<String, Set<String>>, private val files: Map<String, List<String>>) {
    val supportsMacro: Boolean
        get() = files.values.any { lines -> lines.any(::checksMacro) }

    /**
     * Composite programs that only blend the pack's own TAA, so the pack still works without them.
     * Empty when a program also needs a file that no other program uses, since that file could hold another effect or the pack's buffer formats.
     */
    fun taaPrograms(): Set<String> {
        val callers = filesWith(::callsTaa)
        val (taa, others) = programs.entries.partition { (_, used) -> used.any(callers::contains) }
        if (taa.any { !COMPOSITE.matches(it.key.substringAfterLast('/')) }) return emptySet()

        val taaOnly = callers + filesWith(::definesTaa)
        val usedElsewhere = others.flatMapTo(HashSet()) { it.value }
        if (taa.any { (_, used) -> used.any { it !in taaOnly && it !in usedElsewhere } }) return emptySet()
        return taa.mapTo(HashSet()) { it.key }
    }

    private fun filesWith(predicate: (String) -> Boolean): Set<String> =
        files.filterValues { lines -> lines.any(predicate) }.keys

    companion object {
        const val MACRO = "RESOWOLUTION_TEMPORAL"

        private const val TAA_CALL = "DoTAA("
        private const val TAA_DEFINITION = "void DoTAA("
        private val COMPOSITE = Regex("composite\\d*")

        private fun checksMacro(line: String) = MACRO in line && line.trimStart().startsWith('#')

        private fun definesTaa(line: String) = TAA_DEFINITION in line

        private fun callsTaa(line: String) = TAA_CALL in line && !definesTaa(line) && !line.trimStart().startsWith("//")
    }
}
