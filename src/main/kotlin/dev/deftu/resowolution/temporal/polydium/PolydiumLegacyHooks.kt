package dev.deftu.resowolution.temporal.polydium

//? if <1.21 {
/*import dev.deftu.resowolution.temporal.InstanceExtensions
import dev.deftu.resowolution.temporal.VulkanUpscalerPatch
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import org.lwjgl.vulkan.VkDeviceCreateInfo
import org.lwjgl.vulkan.VkInstanceCreateInfo
import org.lwjgl.vulkan.VkPhysicalDevice
import org.polyfrost.polydium.api.PolydiumVulkanHooks

object PolydiumLegacyHooks : PolydiumVulkanHooks {
    override fun beforeCreateInstance(info: VkInstanceCreateInfo, stack: MemoryStack) {
        val names = InstanceExtensions.names(info.ppEnabledExtensionNames())
        if (!VulkanUpscalerPatch.enableInstanceExtensions(InstanceExtensions.available(), names)) return
        val merged = stack.mallocPointer(names.size)
        for (name in names) merged.put(stack.UTF8(name))
        info.ppEnabledExtensionNames(merged.flip())
    }

    override fun beforeCreateDevice(physicalDevice: VkPhysicalDevice, info: VkDeviceCreateInfo, stack: MemoryStack) {
        val patched = VulkanUpscalerPatch.patchDeviceCreateInfo(physicalDevice, info)
        if (patched.address() != info.address()) MemoryUtil.memCopy(patched.address(), info.address(), VkDeviceCreateInfo.SIZEOF.toLong())
    }
}
*///?}
