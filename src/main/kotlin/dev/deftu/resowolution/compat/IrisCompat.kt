package dev.deftu.resowolution.compat

import dev.deftu.resowolution.ResOwOlution
import dev.deftu.resowolution.compat.iris.IrisPackOptions
import dev.deftu.resowolution.compat.iris.PackOptionSet
import dev.deftu.resowolution.compat.iris.PackOverrides
import dev.deftu.resowolution.compat.iris.PackSources
import dev.deftu.resowolution.config.ResOwOlutionConfig
import dev.deftu.resowolution.render.HandMask
import dev.deftu.resowolution.render.ReactiveMask
import dev.deftu.resowolution.render.RenderTargets
import dev.deftu.resowolution.temporal.UpscalerMode
//? if >=26.2 {
import dev.deftu.resowolution.temporal.VulkanAccess
//?}
import net.fabricmc.loader.api.FabricLoader

//? if >=1.21 {
import dev.deftu.resowolution.compat.iris.IrisInternals
import java.io.IOException
//?}

object IrisCompat {
    private const val MOD_ID = "iris"

    private val isLoaded by lazy { FabricLoader.getInstance().isModLoaded(MOD_ID) }

    private val versionFields by lazy {
        if (!isLoaded) return@lazy null
        IrisVersionFields.find(RenderTargets.type).also {
            if (it == null) {
                ResOwOlution.LOGGER.warn("Couldn't find Iris's render target version fields, so Iris shaders will be reloaded whenever the render scale changes")
            }
        }
    }

    private val versions = VersionSource()

    @Volatile
    private var overrides: PackOverrides? = null

    @Volatile
    private var userValuesSaved = false

    private var reloadRequestedFor: Boolean? = null

    @JvmStatic
    val wantsOverrides: Boolean
        get() {
            val config = ResOwOlutionConfig.snapshot
            if (!config.enabled) return false
            return when (config.upscaler) {
                UpscalerMode.SPATIAL -> false

                UpscalerMode.TAAU -> true

                //? if >=26.2 {
                else -> VulkanAccess.isVulkan
                //?} else {
                /*else -> false
                *///?}
            }
        }

    @JvmStatic
    val skippedPrograms: Set<String>
        get() = overrides?.skippedPrograms ?: emptySet()

    @JvmStatic
    fun packTaaState(): PackTaaState {
        if (!isShaderPackInUse) return PackTaaState.NO_PACK
        val applied = overrides ?: return PackTaaState.PACK_TAA
        if (applied.state == PackTaaState.FORCED_OFF && !userValuesSaved) return PackTaaState.PACK_TAA
        return applied.state
    }

    fun handMask(): HandMask? {
        if (!isShaderPackInUse) return null
        //? if >=1.21 {
        return IrisInternals.handMask()
        //?} else {
        /*return null
        *///?}
    }

    fun reactiveMask(): ReactiveMask? {
        if (!isShaderPackInUse) return null
        //? if >=1.21 {
        return IrisInternals.reactiveMask()
        //?} else {
        /*return null
        *///?}
    }

    fun onClientTickEnd() {
        val applied = overrides ?: return
        val wanted = wantsOverrides
        if (wanted == applied.wanted || reloadRequestedFor == wanted || !isShaderPackInUse) return
        reloadRequestedFor = wanted
        //? if >=1.21 {
        try {
            IrisInternals.reload()
        } catch (e: IOException) {
            ResOwOlution.LOGGER.warn("Couldn't reload the Iris shader pack", e)
        }
        //?}
    }

    @JvmStatic
    fun forcePackOptions(options: PackOptionSet, values: Map<String, String>, sources: PackSources): Map<String, String> {
        val resolved = IrisPackOptions.resolve(options, values, sources, wantsOverrides)
        overrides = resolved
        userValuesSaved = false
        reloadRequestedFor = null
        return resolved.values
    }

    @JvmStatic
    fun restoreUserOptions(properties: MutableMap<Any, Any>) {
        overrides?.restoreUserValues(properties)
        userValuesSaved = true
    }

    val isShaderPackInUse: Boolean
        get() {
            if (!isLoaded) return false
            //? if >=1.21 {
            return IrisInternals.isShaderPackInUse
            //?} else {
            /*return false
            *///?}
        }

    @JvmStatic
    fun onScaledTargetChanged(target: Any) {
        if (!isLoaded) return
        val fields = versionFields
        if (fields != null) {
            fields.stamp(target, versions.next())
        } else {
            destroyPipeline()
        }
    }

    @JvmStatic
    fun onScaleChanged() {
        if (isLoaded && versionFields == null) {
            destroyPipeline()
        }
    }

    private fun destroyPipeline() {
        //? if >=1.21 {
        IrisInternals.destroyPipeline()
        //?}
    }
}
