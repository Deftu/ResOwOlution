package dev.deftu.resowolution.temporal.polydium

//? if <1.21 {
/*import dev.deftu.resowolution.temporal.CommandRecorder
import dev.deftu.resowolution.temporal.NativeBridge
import dev.deftu.resowolution.temporal.VulkanBackend
import dev.deftu.resowolution.temporal.VulkanBackendKind
import dev.deftu.resowolution.temporal.VulkanHandles
import dev.deftu.resowolution.temporal.VulkanImage
import java.util.function.Consumer
import org.lwjgl.vulkan.VK
import org.lwjgl.vulkan.VK10
import org.lwjgl.vulkan.VkCommandBuffer
import org.polyfrost.polydium.api.PolydiumVulkan

object PolydiumLegacyVulkan : VulkanBackend {
    private val image = PolydiumVulkan.Image()
    private val textures = IntArray(NativeBridge.IMAGE_COUNT)
    private var textureCount = 0
    private var recorder: CommandRecorder? = null
    private val commands = Consumer<VkCommandBuffer> { recorder?.record(it.address()) }

    override val kind = VulkanBackendKind.POLYDIUM

    val isActive: Boolean
        get() = PolydiumVulkan.active()

    override fun handles(): VulkanHandles? {
        val device = PolydiumVulkan.device() ?: return null
        val physicalDevice = device.physicalDevice
        return VulkanHandles(
            instance = physicalDevice.instance.address(),
            physicalDevice = physicalDevice.address(),
            device = device.address(),
            getInstanceProcAddr = VK.getFunctionProvider().getFunctionAddress("vkGetInstanceProcAddr"),
            getDeviceProcAddr = device.capabilities.vkGetDeviceProcAddr,
        )
    }

    override fun image(texture: Int, out: VulkanImage): Boolean {
        if (!PolydiumVulkan.image(texture, image)) return false
        textures[textureCount++] = texture
        out.set(image.image, image.view, image.format, image.width, image.height, VK10.VK_IMAGE_LAYOUT_GENERAL)
        return true
    }

    override fun record(recorder: CommandRecorder): Int {
        this.recorder = recorder
        try {
            PolydiumVulkan.record(textures, commands)
        } finally {
            this.recorder = null
            clearPending()
        }

        return VK10.VK_SUCCESS
    }

    fun clearPending() {
        textures.fill(0)
        textureCount = 0
    }
}
*///?}
