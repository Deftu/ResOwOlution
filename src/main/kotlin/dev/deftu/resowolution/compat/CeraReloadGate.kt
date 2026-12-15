package dev.deftu.resowolution.compat

import dev.deftu.resowolution.compat.iris.PackOverrides

class CeraReloadGate {
    private var requestedFor: Boolean? = null

    fun shouldReload(applied: PackOverrides?, wanted: Boolean): Boolean {
        if (applied == null || applied.wanted == wanted || requestedFor == wanted) return false
        requestedFor = wanted
        return true
    }

    fun reset() {
        requestedFor = null
    }
}
