package dev.deftu.resowolution.temporal

object InstanceExtensionMerge {
    fun addAvailable(required: Array<String>, available: Set<String>, enabled: MutableCollection<String>): List<String> {
        var missing: ArrayList<String>? = null
        for (extension in required) {
            if (extension in available) {
                enabled.add(extension)
            } else {
                if (missing == null) missing = ArrayList()
                missing.add(extension)
            }
        }

        return missing ?: emptyList()
    }
}
