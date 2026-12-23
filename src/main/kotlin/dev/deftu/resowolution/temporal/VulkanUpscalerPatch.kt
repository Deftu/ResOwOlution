package dev.deftu.resowolution.temporal

//? if >=1.21.11 || <1.21 {
import dev.deftu.resowolution.ResOwOlution
import org.lwjgl.vulkan.VK
import org.lwjgl.vulkan.VkDeviceCreateInfo
import org.lwjgl.vulkan.VkPhysicalDevice

object VulkanUpscalerPatch {
    @JvmStatic
    fun enableInstanceExtensions(availableExtensions: Set<String>, enabledExtensions: MutableCollection<String>): Boolean {
        val mask = TemporalRuntime.enabledProviderMask()
        if (mask == 0) return false

        return try {
            val required = NativeBridge.requiredInstanceExtensions(mask)
            if (required == null) {
                ResOwOlution.LOGGER.warn("Couldn't get the Vulkan instance extensions for temporal upscaling: {}", NativeBridge.lastError())
                return false
            }

            for (extension in InstanceExtensionMerge.addAvailable(required, availableExtensions, enabledExtensions)) {
                ResOwOlution.LOGGER.warn("Vulkan instance extension {} isn't available, so some upscalers may not work", extension)
            }

            true
        } catch (t: Throwable) {
            ResOwOlution.LOGGER.error("Couldn't add the Vulkan instance extensions for temporal upscaling", t)
            false
        }
    }

    @JvmStatic
    fun patchDeviceCreateInfo(physicalDevice: VkPhysicalDevice, createInfo: VkDeviceCreateInfo): VkDeviceCreateInfo {
        val mask = TemporalRuntime.enabledProviderMask()
        if (mask == 0) return createInfo

        return try {
            val getInstanceProcAddr = VK.getFunctionProvider().getFunctionAddress("vkGetInstanceProcAddr")
            val patched = NativeBridge.patchDeviceCreateInfo(mask, physicalDevice.instance.address(), physicalDevice.address(), getInstanceProcAddr, createInfo.address())
            if (patched == 0L || patched == createInfo.address()) {
                ResOwOlution.LOGGER.warn("Couldn't add the Vulkan device features for temporal upscaling: {}", NativeBridge.lastError())
                createInfo
            } else {
                VkDeviceCreateInfo.create(patched)
            }
        } catch (t: Throwable) {
            ResOwOlution.LOGGER.error("Couldn't add the Vulkan device features for temporal upscaling", t)
            createInfo
        }
    }
}
//?}
