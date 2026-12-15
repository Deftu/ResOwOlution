package dev.deftu.resowolution.temporal

//? if >=1.21.11 {
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.VK10

//? if >=26.3 {
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.api.textures.GpuTextureView
//?} else {
/*import com.mojang.blaze3d.textures.GpuTexture
import com.mojang.blaze3d.textures.GpuTextureView
*///?}

//? if >=26.3 {
import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder
import com.mojang.renderpearl.backend.vulkan.VulkanConst
import com.mojang.renderpearl.backend.vulkan.VulkanDevice
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTexture
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTextureView
//?} else if >=26.2 {
/*import com.mojang.blaze3d.vulkan.VulkanCommandEncoder
import com.mojang.blaze3d.vulkan.VulkanConst
import com.mojang.blaze3d.vulkan.VulkanDevice
import com.mojang.blaze3d.vulkan.VulkanGpuTexture
import com.mojang.blaze3d.vulkan.VulkanGpuTextureView
*///?} else {
/*import org.polyfrost.polydium.vulkan.VulkanCommandEncoder
import org.polyfrost.polydium.vulkan.VulkanConst
import org.polyfrost.polydium.vulkan.VulkanDevice
import org.polyfrost.polydium.vulkan.VulkanGpuTexture
import org.polyfrost.polydium.vulkan.VulkanGpuTextureView
*///?}

internal object VulkanRecorder {
    private const val LAYOUT_GENERAL = 1

    fun record(device: VulkanDevice, recorder: CommandRecorder): Int {
        val encoder = device.createCommandEncoder()
        val commandBuffer = encoder.allocateAndBeginTransientCommandBuffer()
        MemoryStack.stackPush().use { stack -> VulkanCommandEncoder.memoryBarrier(commandBuffer, stack) }
        recorder.record(commandBuffer.address())
        MemoryStack.stackPush().use { stack -> VulkanCommandEncoder.memoryBarrier(commandBuffer, stack) }

        val result = VK10.vkEndCommandBuffer(commandBuffer)
        if (result == VK10.VK_SUCCESS) {
            encoder.execute(commandBuffer)
        }

        return result
    }

    fun image(texture: GpuTexture?, view: GpuTextureView?, out: VulkanImage): Boolean {
        val vkTexture = texture as? VulkanGpuTexture ?: return false
        val vkView = view as? VulkanGpuTextureView ?: return false
        out.set(vkTexture.vkImage(), vkView.vkImageView(), VulkanConst.toVk(format(vkTexture)), vkTexture.getWidth(0), vkTexture.getHeight(0), LAYOUT_GENERAL)
        return true
    }

    private fun format(texture: VulkanGpuTexture) =
        //? if >=26.2 {
        texture.format
        //?} else {
        /*texture.gpuFormat()
        *///?}
}
//?}
