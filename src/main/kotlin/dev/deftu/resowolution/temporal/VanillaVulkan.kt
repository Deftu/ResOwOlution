package dev.deftu.resowolution.temporal

//? if >=26.2 {
import com.mojang.blaze3d.systems.RenderSystem
import org.lwjgl.vulkan.VK

//? if >=26.3 {
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.api.textures.GpuTextureView
import com.mojang.renderpearl.backend.vulkan.VulkanDevice
import com.mojang.renderpearl.frontend.FrontendGpuDevice
//?} else {
/*import com.mojang.blaze3d.textures.GpuTexture
import com.mojang.blaze3d.textures.GpuTextureView
import com.mojang.blaze3d.vulkan.VulkanDevice
*///?}

internal object VanillaVulkan : VulkanBackend {
    override val kind = VulkanBackendKind.VANILLA

    val isActive: Boolean
        get() = device() != null

    override fun handles(): VulkanHandles? {
        val device = device() ?: return null
        val vkDevice = device.vkDevice()
        val physicalDevice = vkDevice.physicalDevice
        return VulkanHandles(
            instance = physicalDevice.instance.address(),
            physicalDevice = physicalDevice.address(),
            device = vkDevice.address(),
            getInstanceProcAddr = VK.getFunctionProvider().getFunctionAddress("vkGetInstanceProcAddr"),
            getDeviceProcAddr = vkDevice.capabilities.vkGetDeviceProcAddr,
        )
    }

    override fun record(recorder: CommandRecorder): Int {
        val device = device() ?: return VulkanBackend.NOT_RECORDED
        return VulkanRecorder.record(device, recorder)
    }

    override fun image(texture: GpuTexture?, view: GpuTextureView?, out: VulkanImage): Boolean = VulkanRecorder.image(texture, view, out)

    fun device(): VulkanDevice? {
        //? if >=26.3 {
        val device = RenderSystem.tryGetDevice() as? FrontendGpuDevice
        //?} else {
        /*val device = RenderSystem.tryGetDevice()
        *///?}
        return device?.backend as? VulkanDevice
    }
}
//?}
