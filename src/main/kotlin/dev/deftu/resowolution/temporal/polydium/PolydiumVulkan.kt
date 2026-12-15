package dev.deftu.resowolution.temporal.polydium

//? if >=1.21.11 && <26.2 {
/*import com.mojang.blaze3d.textures.GpuTexture
import com.mojang.blaze3d.textures.GpuTextureView
import dev.deftu.resowolution.temporal.CommandRecorder
import dev.deftu.resowolution.temporal.VulkanBackend
import dev.deftu.resowolution.temporal.VulkanBackendKind
import dev.deftu.resowolution.temporal.VulkanHandles
import dev.deftu.resowolution.temporal.VulkanImage
import dev.deftu.resowolution.temporal.VulkanRecorder
import org.lwjgl.vulkan.VK
import org.lwjgl.vulkan.VK10
import org.polyfrost.polydium.vulkan.VulkanActive
import org.polyfrost.polydium.vulkan.VulkanDevice
import java.lang.ref.WeakReference

object PolydiumVulkan : VulkanBackend {
    private var functionsDevice: WeakReference<VulkanDevice>? = null
    private var getDeviceProcAddr = 0L

    override val kind = VulkanBackendKind.POLYDIUM

    val isActive: Boolean
        get() = VulkanActive.active && VulkanDevice.active != null

    override val deviceZeroToOne: Boolean
        get() = VulkanActive.zZeroToOne()

    override fun handles(): VulkanHandles? {
        val device = activeDevice() ?: return null
        val vkDevice = device.vkDevice()
        val physicalDevice = vkDevice.physicalDevice
        val instance = device.instance().vkInstance()
        return VulkanHandles(
            instance = instance.address(),
            physicalDevice = physicalDevice.address(),
            device = vkDevice.address(),
            getInstanceProcAddr = getInstanceProcAddr(),
            getDeviceProcAddr = getDeviceProcAddr,
        )
    }

    override fun image(texture: GpuTexture?, view: GpuTextureView?, out: VulkanImage): Boolean {
        return VulkanRecorder.image(texture, view, out)
    }

    override fun record(recorder: CommandRecorder): Int {
        val device = activeDevice() ?: return VulkanBackend.NOT_RECORDED
        return VulkanRecorder.record(device, recorder)
    }

    private fun getInstanceProcAddr(): Long {
        return VK.getFunctionProvider().getFunctionAddress("vkGetInstanceProcAddr")
    }

    private fun activeDevice(): VulkanDevice? {
        if (!VulkanActive.active) {
            return null
        }

        val device = VulkanDevice.active ?: return null
        if (device !== functionsDevice?.get()) {
            loadFunctions(device)
        }

        return device
    }

    private fun loadFunctions(device: VulkanDevice) {
        val instance = device.instance().vkInstance()
        val deviceProcAddr = VK10.vkGetInstanceProcAddr(instance, "vkGetDeviceProcAddr")
        check(deviceProcAddr != 0L) { "vkGetDeviceProcAddr isn't available" }
        getDeviceProcAddr = deviceProcAddr
        functionsDevice = WeakReference(device)
    }
}
*///?}
