package dev.deftu.resowolution.temporal.vulkanmod

//? if =1.21.11 {
/*import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.textures.GpuTexture
import com.mojang.blaze3d.textures.GpuTextureView
import dev.deftu.resowolution.temporal.CommandRecorder
import dev.deftu.resowolution.temporal.NativeBridge
import dev.deftu.resowolution.temporal.TemporalRuntime
import dev.deftu.resowolution.temporal.VulkanBackendKind
import dev.deftu.resowolution.temporal.VulkanBackend
import dev.deftu.resowolution.temporal.VulkanHandles
import dev.deftu.resowolution.temporal.VulkanImage
import dev.deftu.resowolution.temporal.VulkanUpscalerPatch
import net.vulkanmod.render.engine.VkGpuTexture
import net.vulkanmod.vulkan.Renderer
import net.vulkanmod.vulkan.VRenderSystem
import net.vulkanmod.vulkan.device.DeviceManager
import org.lwjgl.PointerBuffer
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import org.lwjgl.vulkan.VK
import org.lwjgl.vulkan.VK10
import org.lwjgl.vulkan.VkCommandBuffer
import org.lwjgl.vulkan.VkExtensionProperties
import org.lwjgl.vulkan.VkImageCopy
import java.nio.ByteBuffer
import net.vulkanmod.vulkan.texture.VulkanImage as VulkanModImage

object VulkanModVulkan : VulkanBackend {
    private const val LAYOUT_UNDEFINED = 0
    private const val LAYOUT_GENERAL = 1
    private const val LAYOUT_SHADER_READ_ONLY = 5
    private const val LAYOUT_TRANSFER_SRC = 6
    private const val LAYOUT_TRANSFER_DST = 7
    private const val STAGE_ALL_COMMANDS = 0x10000
    private const val ACCESS_MEMORY = 0x8000 or 0x10000
    private const val USAGE_TRANSFER_DST = 2

    private val pending = ArrayList<VulkanModImage>(NativeBridge.IMAGE_COUNT)
    private var pendingLayouts = IntArray(NativeBridge.IMAGE_COUNT)
    private val instanceExtensionNames = ArrayList<ByteBuffer>()
    private var instanceExtensions: PointerBuffer? = null

    override val kind = VulkanBackendKind.VULKANMOD

    val isActive: Boolean
        get() = DeviceManager.vkDevice != null

    override fun handles(): VulkanHandles? {
        val device = DeviceManager.vkDevice ?: return null
        val physicalDevice = DeviceManager.physicalDevice ?: return null
        return VulkanHandles(
            instance = physicalDevice.instance.address(),
            physicalDevice = physicalDevice.address(),
            device = device.address(),
            getInstanceProcAddr = getInstanceProcAddr(),
            getDeviceProcAddr = device.capabilities.vkGetDeviceProcAddr,
        )
    }

    override fun image(texture: GpuTexture?, view: GpuTextureView?, out: VulkanImage): Boolean {
        val image = vulkanImage(texture) ?: return false
        if (!containsImage(pending, image)) {
            pending.add(image)
        }

        out.set(image.id, image.imageView, image.format, image.width, image.height, LAYOUT_GENERAL)
        return true
    }

    override fun outputImage(target: RenderTarget, out: VulkanImage): Boolean {
        val texture = target.colorTexture
        val image = vulkanImage(texture) ?: return false
        val swapchain = containsImage(Renderer.getInstance().swapChain.images, image)
        if (swapchain && !VulkanModTargets.swapchainTransferDst) return false
        return image(texture, null, out)
    }

    override fun record(recorder: CommandRecorder): Int {
        try {
            if (!Renderer.isRecording()) return VulkanBackend.NOT_RECORDED

            val count = pending.size
            if (pendingLayouts.size < count) {
                pendingLayouts = IntArray(count)
            }
            val layouts = pendingLayouts
            for (index in 0 until count) {
                layouts[index] = pending[index].currentLayout
            }

            suspendRenderPass { commandBuffer, stack ->
                try {
                    for (index in 0 until count) {
                        transition(stack, commandBuffer, pending[index], LAYOUT_GENERAL)
                    }

                    recorder.record(commandBuffer.address())
                } finally {
                    for (index in 0 until count) {
                        transition(stack, commandBuffer, pending[index], restorable(layouts[index]))
                    }
                }
            }

            return 0
        } finally {
            pending.clear()
        }
    }

    fun clearPending() {
        pending.clear()
    }

    fun copy(source: GpuTexture, destination: GpuTexture, width: Int, height: Int): Boolean {
        val src = vulkanImage(source) ?: return false
        val dst = vulkanImage(destination) ?: return false
        if (!Renderer.isRecording() || src.format != dst.format) return false

        val sourceLayout = src.currentLayout
        suspendRenderPass { commandBuffer, stack ->
            transition(stack, commandBuffer, src, LAYOUT_TRANSFER_SRC)
            transition(stack, commandBuffer, dst, LAYOUT_TRANSFER_DST)
            val region = VkImageCopy.calloc(1, stack)
            region.srcSubresource().aspectMask(src.aspect).mipLevel(0).baseArrayLayer(0).layerCount(1)
            region.dstSubresource().aspectMask(dst.aspect).mipLevel(0).baseArrayLayer(0).layerCount(1)
            region.extent().set(width, height, 1)
            VK10.vkCmdCopyImage(commandBuffer, src.id, LAYOUT_TRANSFER_SRC, dst.id, LAYOUT_TRANSFER_DST, region)
            transition(stack, commandBuffer, dst, LAYOUT_SHADER_READ_ONLY)
            transition(stack, commandBuffer, src, restorable(sourceLayout))
        }

        return true
    }

    @JvmStatic
    fun withUpscalerInstanceExtensions(original: PointerBuffer?): PointerBuffer? {
        if (TemporalRuntime.enabledProviderMask() == 0) return original

        val names = LinkedHashSet<String>()
        if (original != null) {
            for (index in original.position() until original.limit()) {
                names.add(original.getStringUTF8(index))
            }
        }

        if (!VulkanUpscalerPatch.enableInstanceExtensions(availableInstanceExtensions(), names)) return original

        instanceExtensions?.let(MemoryUtil::memFree)
        instanceExtensionNames.forEach(MemoryUtil::memFree)
        instanceExtensionNames.clear()
        val merged = MemoryUtil.memAllocPointer(names.size)
        for (name in names) {
            val encoded = MemoryUtil.memUTF8(name)
            instanceExtensionNames.add(encoded)
            merged.put(encoded)
        }

        merged.flip()
        instanceExtensions = merged
        return merged
    }

    @JvmStatic
    fun swapchainUsage(usage: Int, supportedUsage: Int): Int {
        val wanted = TemporalRuntime.enabledProviderMask() != 0 && supportedUsage and USAGE_TRANSFER_DST != 0
        VulkanModTargets.swapchainTransferDst = wanted
        return if (wanted) usage or USAGE_TRANSFER_DST else usage
    }

    @JvmStatic
    fun bindWorldTarget(): Boolean {
        val color = VulkanModTargets.worldColor as? VkGpuTexture ?: return false
        val cull = VRenderSystem.cull
        color.getFbo(VulkanModTargets.worldDepth).bind()
        // VkGlFramebuffer binds with an unflipped viewport and culling off; rebindMainTarget's draws need the
        // main pass's flipped viewport and culling.
        Renderer.setViewportState(0, 0, color.getWidth(0), color.getHeight(0))
        VRenderSystem.cull = cull
        return true
    }

    private fun containsImage(images: List<VulkanModImage>, image: VulkanModImage): Boolean {
        for (index in 0 until images.size) {
            if (images[index] === image) return true
        }

        return false
    }

    private fun vulkanImage(texture: GpuTexture?): VulkanModImage? {
        val image = (texture as? VkGpuTexture)?.vulkanImage ?: return null
        return if (image.id == 0L) null else image
    }

    private inline fun suspendRenderPass(block: (VkCommandBuffer, MemoryStack) -> Unit) {
        val renderer = Renderer.getInstance()
        val framebuffer = renderer.boundFramebuffer
        val renderPass = renderer.boundRenderPass
        val commandBuffer = Renderer.getCommandBuffer()
        renderer.endRenderPass(commandBuffer)
        try {
            MemoryStack.stackPush().use { stack -> block(commandBuffer, stack) }
        } finally {
            val mainPass = renderer.mainPass
            when {
                framebuffer == null || renderPass == null -> {}
                framebuffer === mainPass.mainFramebuffer -> mainPass.rebindMainTarget()
                else -> renderer.beginRenderPass(renderPass, framebuffer)
            }
        }
    }

    private fun transition(stack: MemoryStack, commandBuffer: VkCommandBuffer, image: VulkanModImage, layout: Int) {
        if (image.currentLayout == layout) return
        VulkanModImage.transitionLayout(stack, commandBuffer, image, image.currentLayout, layout, STAGE_ALL_COMMANDS, ACCESS_MEMORY, STAGE_ALL_COMMANDS, ACCESS_MEMORY)
    }

    private fun restorable(layout: Int): Int =
        if (layout == LAYOUT_UNDEFINED || layout == LAYOUT_GENERAL) LAYOUT_SHADER_READ_ONLY else layout

    private fun availableInstanceExtensions(): Set<String> {
        MemoryStack.stackPush().use { stack ->
            val count = stack.mallocInt(1)
            if (VK10.vkEnumerateInstanceExtensionProperties(null as String?, count, null) != VK10.VK_SUCCESS) return emptySet()
            val properties = VkExtensionProperties.malloc(count.get(0), stack)
            if (VK10.vkEnumerateInstanceExtensionProperties(null as String?, count, properties) != VK10.VK_SUCCESS) return emptySet()
            return properties.map { it.extensionNameString() }.toSet()
        }
    }

    private fun getInstanceProcAddr(): Long = VK.getFunctionProvider().getFunctionAddress("vkGetInstanceProcAddr")
}
*///?}
