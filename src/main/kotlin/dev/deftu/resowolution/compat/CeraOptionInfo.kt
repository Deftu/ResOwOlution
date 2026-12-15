package dev.deftu.resowolution.compat

class CeraOptionInfo(val name: String, val values: List<String>, val index: Int, val isDefault: Boolean) {
    val value: String?
        get() = values.getOrNull(index)
}
