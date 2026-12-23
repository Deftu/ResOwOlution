package dev.deftu.resowolution.temporal

//? if >=1.21.11 || <1.21 {
import com.mojang.blaze3d.pipeline.RenderTarget
import dev.deftu.resowolution.render.HandMask
import dev.deftu.resowolution.render.NO_TEXTURE
import dev.deftu.resowolution.render.ObjectMotion
import dev.deftu.resowolution.render.ReactiveMask

//? if =1.21.11 {
/*import dev.deftu.resowolution.temporal.vulkanmod.VulkanModTargets
import dev.deftu.resowolution.temporal.vulkanmod.VulkanModVulkan
*///?} else if <1.21 {
/*import dev.deftu.resowolution.temporal.polydium.PolydiumLegacyVulkan
*///?}

internal object TemporalImages {
    private val colorImage = VulkanImage()
    private val depthImage = VulkanImage()
    private val outputImage = VulkanImage()
    private val opaqueDepthView = TextureViewCache()
    private val handDepthView = TextureViewCache()
    private val noHandDepthView = TextureViewCache()
    private val objectMotionView = TextureViewCache()

    fun put(
        images: LongArray,
        imageInfo: IntArray,
        scaled: RenderTarget,
        main: RenderTarget,
        handMask: HandMask?,
        reactive: ReactiveMask?,
        objectMotion: ObjectMotion?,
        //? if <1.21 {
        /*depth: Int,
        *///?}
    ): Boolean {
        val backend = VulkanAccess.backend() ?: return false
        //? if >=1.21.11 {
        if (!backend.image(scaled.colorTexture, scaled.colorTextureView, colorImage) ||
            !backend.image(scaled.depthTexture, scaled.depthTextureView, depthImage) ||
            !backend.outputImage(main, outputImage)
        ) {
            return false
        }
        //?} else {
        /*if (!backend.image(scaled.colorTextureId, colorImage) ||
            !backend.image(depth, depthImage) ||
            !backend.image(main.colorTextureId, outputImage)
        ) {
            return false
        }
        *///?}

        put(images, imageInfo, NativeBridge.IMAGE_COLOR, colorImage)
        put(images, imageInfo, NativeBridge.IMAGE_DEPTH, depthImage)
        put(images, imageInfo, NativeBridge.IMAGE_OUTPUT, outputImage)
        put(images, imageInfo, NativeBridge.IMAGE_MOTION, null)
        putMatching(images, imageInfo, NativeBridge.IMAGE_OPAQUE_DEPTH, opaqueDepthView.image(backend, if (reactive == null) NO_TEXTURE else reactive.opaqueDepth), depthImage)

        val handDepth = handDepthView.image(backend, if (handMask == null) NO_TEXTURE else handMask.withHand)
        val noHandDepth = noHandDepthView.image(backend, if (handMask == null) NO_TEXTURE else handMask.withoutHand)
        val handPair = handDepth != null && noHandDepth != null && handDepth.matches(depthImage) && noHandDepth.matches(depthImage)
        put(images, imageInfo, NativeBridge.IMAGE_HAND_DEPTH, if (handPair) handDepth else null)
        put(images, imageInfo, NativeBridge.IMAGE_NO_HAND_DEPTH, if (handPair) noHandDepth else null)
        putMatching(images, imageInfo, NativeBridge.IMAGE_OBJECT_MOTION, objectMotionView.image(backend, if (objectMotion == null) NO_TEXTURE else objectMotion.texture), depthImage)
        return true
    }

    fun close() {
        opaqueDepthView.close()
        handDepthView.close()
        noHandDepthView.close()
        objectMotionView.close()
        //? if =1.21.11 {
        /*if (VulkanModTargets.isLoaded) VulkanModVulkan.clearPending()
        *///?} else if <1.21 {
        /*if (VulkanAccess.isVulkan) PolydiumLegacyVulkan.clearPending()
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
