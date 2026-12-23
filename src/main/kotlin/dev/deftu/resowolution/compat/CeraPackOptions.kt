package dev.deftu.resowolution.compat

import dev.deftu.resowolution.compat.iris.IrisPackOptions
import dev.deftu.resowolution.compat.iris.PackOptionSet
import dev.deftu.resowolution.compat.iris.PackSources

object CeraPackOptions {
    private val TOGGLE = listOf("false", "true")

    fun resolve(options: List<CeraOptionInfo>, sources: PackSources, wanted: Boolean): CeraPackResolution {
        val byName = LinkedHashMap<String, CeraOptionInfo>()
        for (option in options) byName[option.name] = option

        val booleans = byName.values.filter { it.values == TOGGLE }.mapTo(HashSet()) { it.name }
        val strings = byName.values.filter { it.values != TOGGLE }.associate { it.name to it.values }
        val values = byName.values.filter { !it.isDefault }.mapNotNull { option -> option.value?.let { option.name to it } }.toMap()
        val overrides = IrisPackOptions.resolve(PackOptionSet(booleans, strings), values, sources, wanted)
        val assignments = overrides.values.filter { (name, value) -> byName[name]?.let { it.value != value } == true }
        return CeraPackResolution(overrides, assignments)
    }

    fun restoreSavedFile(lines: List<String>, resolution: CeraPackResolution): List<String> {
        val saved = LinkedHashMap<Any, Any>()
        val other = ArrayList<String>()
        for (line in lines) {
            val parts = line.split('=', limit = 2)
            if (parts.size == 2) {
                saved[parts[0].trim()] = parts[1].trim()
            } else if (line.isNotBlank()) {
                other += line
            }
        }

        val restored = LinkedHashMap(saved)
        resolution.overrides.restoreUserValues(restored)
        val forced = resolution.overrides.values
        val result = ArrayList(other)
        for (key in LinkedHashSet(saved.keys + restored.keys)) {
            val savedValue = saved[key]
            val value = if (savedValue != null && savedValue != forced[key]) savedValue else restored[key]
            if (value != null) result += "$key=$value"
        }

        return result
    }
}
