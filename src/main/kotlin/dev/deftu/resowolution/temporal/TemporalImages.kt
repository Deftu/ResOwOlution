package dev.deftu.resowolution.temporal

//? if >=1.21.11 {
import com.mojang.blaze3d.pipeline.RenderTarget
import dev.deftu.resowolution.render.HandMask
import dev.deftu.resowolution.render.ObjectMotion
import dev.deftu.resowolution.render.ReactiveMask

//? if =1.21.11 {
/*import dev.deftu.resowolution.temporal.vulkanmod.VulkanModTargets
import dev.deftu.resowolution.temporal.vulkanmod.VulkanModVulkan
*///?}

internal object TemporalImages {
    private val colorImage = VulkanImage()
    private val depthImage = VulkanImage()
    private val outputImage = VulkanImage()
    private val opaqueDepthView = TextureViewCache()
    private val handDepthView = TextureViewCache()
    private val noHandDepthView = TextureViewCache()
    private val objectMotionView = TextureViewCache()

    fun put(images: LongArray, imageInfo: IntArray, scaled: RenderTarget, main: RenderTarget, handMask: HandMask?, reactive: ReactiveMask?, objectMotion: ObjectMotion?): Boolean {
        val backend = VulkanAccess.backend() ?: return false
        if (!backend.image(scaled.colorTexture, scaled.colorTextureView, colorImage) ||
            !backend.image(scaled.depthTexture, scaled.depthTextureView, depthImage) ||
            !backend.outputImage(main, outputImage)
        ) {
            return false
        }

        put(images, imageInfo, NativeBridge.IMAGE_COLOR, colorImage)
        put(images, imageInfo, NativeBridge.IMAGE_DEPTH, depthImage)
        put(images, imageInfo, NativeBridge.IMAGE_OUTPUT, outputImage)
        put(images, imageInfo, NativeBridge.IMAGE_MOTION, null)
        putMatching(images, imageInfo, NativeBridge.IMAGE_OPAQUE_DEPTH, opaqueDepthView.image(backend, reactive?.opaqueDepth), depthImage)

        val handDepth = handDepthView.image(backend, handMask?.withHand)
        val noHandDepth = noHandDepthView.image(backend, handMask?.withoutHand)
        val handPair = handDepth != null && noHandDepth != null && handDepth.matches(depthImage) && noHandDepth.matches(depthImage)
        put(images, imageInfo, NativeBridge.IMAGE_HAND_DEPTH, if (handPair) handDepth else null)
        put(images, imageInfo, NativeBridge.IMAGE_NO_HAND_DEPTH, if (handPair) noHandDepth else null)
        putMatching(images, imageInfo, NativeBridge.IMAGE_OBJECT_MOTION, objectMotionView.image(backend, objectMotion?.texture), depthImage)
        return true
    }

    fun close() {
        opaqueDepthView.close()
        handDepthView.close()
        noHandDepthView.close()
        objectMotionView.close()
        //? if =1.21.11 {
        /*if (VulkanModTargets.isLoaded) VulkanModVulkan.clearPending()
        *///?}
    }

    private fun put(images: LongArray, imageInfo: IntArray, slot: Int, image: VulkanImage?) {
        if (image == null) {
            NativeBridge.clearImage(images, imageInfo, slot)
        } else {
            NativeBridge.putImage(images, imageInfo, slot, image.image, image.view, image.format, image.width, image.height, image.layout)
        }
    }

    private fun putMatching(images: LongArray, imageInfo: IntArray, slot: Int, image: VulkanImage?, depth: VulkanImage) {
        put(images, imageInfo, slot, if (image != null && image.matches(depth)) image else null)
    }
}
//?}
