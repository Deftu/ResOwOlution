package dev.deftu.resowolution.compat.iris

import dev.deftu.resowolution.compat.PackTaaState

class PackOverrides(
    val values: Map<String, String>,
    val state: PackTaaState,
    val wanted: Boolean,
    private val userValues: Map<String, String?>,
) {
    fun restoreUserValues(properties: MutableMap<Any, Any>) {
        for ((name, value) in userValues) {
            if (value != null) {
                properties[name] = value
            } else {
                properties.remove(name)
            }
        }
    }
}
