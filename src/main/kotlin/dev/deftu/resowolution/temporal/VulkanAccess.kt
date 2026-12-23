package dev.deftu.resowolution.temporal

import dev.deftu.resowolution.ResOwOlution

//? if >=1.21.11 && <26.2 {
/*import dev.deftu.resowolution.temporal.polydium.PolydiumVulkan
import net.fabricmc.loader.api.FabricLoader
*///?} else if <1.21 {
/*import dev.deftu.resowolution.temporal.polydium.PolydiumLegacyVulkan
*///?}

//? if =1.21.11 {
/*import dev.deftu.resowolution.temporal.vulkanmod.VulkanModTargets
import dev.deftu.resowolution.temporal.vulkanmod.VulkanModVulkan
*///?}

object VulkanAccess {
    private const val VK_SUCCESS = 0

    //? if >=1.21.11 && <26.2 {
    /*private val polydiumLoaded = FabricLoader.getInstance().isModLoaded("polydium")
    *///?} else if <1.21 {
    /*// Polydium has no Vulkan renderer on 1.8.9 before 1.5.0.
    private val polydiumLoaded = VulkanAccess::class.java.getResource("/org/polyfrost/polydium/api/PolydiumVulkan.class") != null
    *///?}

    @Volatile
    private var reportedRecordFailure = false

    val backendKind: VulkanBackendKind?
        get() = backend()?.kind

    val isVulkan: Boolean
        get() = backend() != null

    val isDepthZeroToOne: Boolean
        get() {
            val backend = backend() ?: return true
            return DepthRange.isZeroToOne(backend.deviceZeroToOne, backend.kind)
        }

    fun handles(): VulkanHandles? = backend()?.handles()

    fun record(recorder: CommandRecorder): Boolean {
        return try {
            val backend = backend() ?: return false
            val result = backend.record(recorder)
            if (result == VulkanBackend.NOT_RECORDED) {
                return false
            }

            if (result != VK_SUCCESS) {
                reportRecordFailure("vkEndCommandBuffer returned $result", null)
                return false
            }

            true
        } catch (t: Throwable) {
            reportRecordFailure("an exception was thrown", t)
            false
        }
    }

    internal fun backend(): VulkanBackend? {
        //? if >=26.2 {
        return if (VanillaVulkan.isActive) VanillaVulkan else null
        //?} else if >=1.21.11 {
        /*if (polydiumLoaded && PolydiumVulkan.isActive) return PolydiumVulkan
        //? if =1.21.11 {
        /^if (VulkanModTargets.isLoaded && VulkanModVulkan.isActive) return VulkanModVulkan
        ^///?}
        return null
        *///?} else if >=1.21 {
        /*return null
        *///?} else {
        /*return if (polydiumLoaded && PolydiumLegacyVulkan.isActive) PolydiumLegacyVulkan else null
        *///?}
    }

    private fun reportRecordFailure(reason: String, error: Throwable?) {
        if (reportedRecordFailure) {
            return
        }

        reportedRecordFailure = true
        ResOwOlution.LOGGER.error("Couldn't record temporal upscaling commands: {}", reason, error)
    }
}
