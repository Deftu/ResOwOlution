package dev.deftu.resowolution.render

//? if >=1.21.11 {
import com.mojang.blaze3d.systems.RenderSystem
import dev.deftu.resowolution.ResOwOlution
import dev.deftu.resowolution.temporal.VulkanAccess
import dev.deftu.resowolution.temporal.DepthRange
import java.nio.ByteBuffer
import java.util.function.Supplier
import net.minecraft.client.renderer.MappableRingBuffer
import net.minecraft.resources.Identifier

//? if >=26.4 {
/*import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.renderpearl.api.pipeline.RenderPassLayout
import net.minecraft.client.renderer.RenderPassLayouts
*///?} else if >=26.3 {
import com.mojang.renderpearl.api.pipeline.RenderPipeline
//?}

//? if >=26.3 {
import com.mojang.renderpearl.api.GpuFormat
import com.mojang.renderpearl.api.commands.RenderPass
import com.mojang.renderpearl.api.commands.RenderPassDescriptor
import com.mojang.renderpearl.api.pipeline.BindGroupLayout
import com.mojang.renderpearl.api.pipeline.ColorTargetState
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology
import com.mojang.renderpearl.api.pipeline.UniformType
import com.mojang.renderpearl.api.textures.FilterMode
import com.mojang.renderpearl.api.textures.GpuTextureView
import java.util.Optional
//?} else if >=26.2 {
/*import com.mojang.blaze3d.GpuFormat
import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.pipeline.BindGroupLayout
import com.mojang.blaze3d.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.shaders.UniformType
import com.mojang.blaze3d.systems.RenderPass
import com.mojang.blaze3d.systems.RenderPassDescriptor
import com.mojang.blaze3d.textures.FilterMode
import com.mojang.blaze3d.textures.GpuTextureView
import java.util.Optional
*///?} else {
/*import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.shaders.UniformType
import com.mojang.blaze3d.systems.RenderPass
import com.mojang.blaze3d.textures.FilterMode
import com.mojang.blaze3d.textures.GpuTextureView
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.VertexFormat
import java.util.OptionalInt
*///?}

//? if <26.1 {
/*import com.mojang.blaze3d.platform.DepthTestFunction
*///?}

import dev.deftu.resowolution.mixin.mipbias.GlSamplerAccessor
import org.lwjgl.opengl.GL14C
import org.lwjgl.opengl.GL33C

//? if >=26.3 {
import com.mojang.renderpearl.api.textures.GpuSampler
import com.mojang.renderpearl.backend.vulkan.VulkanDevice
//?} else if >=26.2 {
/*import com.mojang.blaze3d.textures.GpuSampler
import com.mojang.blaze3d.vulkan.VulkanDevice
*///?} else {
/*import com.mojang.blaze3d.textures.GpuSampler
*///?}

//? if <26.2 {
/*import com.mojang.blaze3d.opengl.GlRenderPipeline
import com.mojang.blaze3d.opengl.GlStateManager
import com.mojang.blaze3d.opengl.GlTexture
import dev.deftu.resowolution.temporal.EntityMotionFrame
import org.lwjgl.opengl.GL11C
import org.lwjgl.opengl.GL20C
import org.lwjgl.opengl.GL30C
*///?}

//? if =1.21.11 {
/*import dev.deftu.resowolution.temporal.vulkanmod.VulkanModTargets
*///?}

//? if >=26.2 {
import dev.deftu.resowolution.mixin.vulkan.GpuDeviceAccessor
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.VK10
import org.lwjgl.vulkan.VkPhysicalDeviceProperties
//?}

//? if >=26.3 {
internal const val SHADER_SUFFIX = ""
//?} else {
/*internal const val SHADER_SUFFIX = "_legacy"
*///?}

//? if >=26.4 {
/*internal val halfFloatLayout = RenderPassLayout.simple("${ResOwOlution.NAME} half float", GpuFormat.RGBA16_FLOAT)
private val dualColorLayout = RenderPassLayout.simple("${ResOwOlution.NAME} dual color", GpuFormat.RGBA8_UNORM, 2)
*///?}

//? if >=26.2 {
internal fun dualOutputAvailable(): Boolean = true

internal fun dualOutputWorks(variant: Int, pipeline: RenderPipeline): Boolean = true
//?} else {
/*// Render passes here take one color target, so the screen is attached as a second one by hand.
private var glDualOutputBroken = false
private val glDualOutputVerified = BooleanArray(EntityMotionFrame.TAAU_VARIANTS)
private val bothColorBuffers = intArrayOf(GL30C.GL_COLOR_ATTACHMENT0, GL30C.GL_COLOR_ATTACHMENT1)

internal fun dualOutputAvailable(): Boolean {
    //? if =1.21.11 {
    /^if (VulkanModTargets.isLoaded) return false
    ^///?}
    return !glDualOutputBroken && !VulkanAccess.isVulkan
}

// The legacy shaders declare outputs without locations, so the linker places them.
internal fun dualOutputWorks(variant: Int, pipeline: RenderPipeline): Boolean {
    if (glDualOutputVerified[variant]) return true
    if (glDualOutputBroken) return false
    val compiled = RenderSystem.getDevice().precompilePipeline(pipeline) as? GlRenderPipeline
    val program = if (compiled != null && compiled.isValid) compiled.program().programId else 0
    val works = program != 0 &&
        DualOutput.locationsUsable(GL30C.glGetFragDataLocation(program, "fragColor"), GL30C.glGetFragDataLocation(program, "screenColor"))
    if (works) glDualOutputVerified[variant] = true else glDualOutputBroken = true
    return works
}

internal fun attachScreenOutput(second: GpuTextureView) {
    GlStateManager._glFramebufferTexture2D(GL30C.GL_FRAMEBUFFER, GL30C.GL_COLOR_ATTACHMENT1, GL11C.GL_TEXTURE_2D, (second.texture() as GlTexture).glId(), 0)
    GL20C.glDrawBuffers(bothColorBuffers)
}

internal fun detachScreenOutput() {
    GL20C.glDrawBuffers(GL30C.GL_COLOR_ATTACHMENT0)
    GlStateManager._glFramebufferTexture2D(GL30C.GL_FRAMEBUFFER, GL30C.GL_COLOR_ATTACHMENT1, GL11C.GL_TEXTURE_2D, 0, 0)
}
*///?}

internal fun resourceId(path: String): Identifier = Identifier.fromNamespaceAndPath(ResOwOlution.ID, path)

internal fun RenderPipeline.Builder.forScreenPass(uniformBlock: String, vararg samplers: String): RenderPipeline.Builder {
    //? if >=26.4 {
    /*withVertexShader("core/screentriangle")
    *///?} else {
    withVertexShader("core/screenquad")
    //?}
    //? if >=26.2 {
    val layout = BindGroupLayout.builder()
    for (name in samplers) {
        //? if >=26.3 {
        layout.withUniform(name, UniformType.COMBINED_IMAGE_SAMPLER)
        //?} else {
        /*layout.withSampler(name)
        *///?}
    }
    withBindGroupLayout(layout.withUniform(uniformBlock, UniformType.UNIFORM_BUFFER).build())
    withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
    withColorTargetState(ColorTargetState.DEFAULT)
    //?} else {
    /*for (name in samplers) withSampler(name)
    withUniform(uniformBlock, UniformType.UNIFORM_BUFFER)
    withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
    *///?}
    //? if <26.1 {
    /*withDepthWrite(false)
    withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
    *///?}
    return this
}

internal fun RenderPipeline.Builder.withHalfFloatOutput(): RenderPipeline.Builder {
    //? if >=26.2 && <26.4 {
    withColorTargetState(ColorTargetState(Optional.empty(), GpuFormat.RGBA16_FLOAT, ColorTargetState.WRITE_ALL))
    //?}
    return this
}

internal fun RenderPipeline.Builder.withSecondColorTarget(): RenderPipeline.Builder {
    //? if >=26.2 {
    withColorTargetState(1, ColorTargetState.DEFAULT)
    //?}
    return this
}

internal fun RenderPipeline.Builder.withDepthRange(): RenderPipeline.Builder {
    if (DepthRange.isZeroToOne(deviceZeroToOne(), VulkanAccess.backendKind)) withShaderDefine("DEPTH_ZERO_TO_ONE")
    return this
}

private fun deviceZeroToOne(): Boolean? {
    //? if >=26.2 {
    return RenderSystem.getDevice().deviceInfo.isZZeroToOne()
    //?} else if >=26.1 {
    /*return RenderSystem.getDevice().isZZeroToOne()
    *///?} else {
    /*return null
    *///?}
}

internal fun isPipelineReady(pipeline: RenderPipeline): Boolean {
    //? if =26.3 {
    return RenderSystem.getCompiledPipelineNullable(pipeline) != null
    //?} else {
    /*return true
    *///?}
}

internal inline fun mapInfo(info: MappableRingBuffer, write: (ByteBuffer) -> Unit) {
    //? if >=26.2 {
    info.currentBuffer().map(false, true).use { write(it.data()) }
    //?} else {
    /*RenderSystem.getDevice().createCommandEncoder().mapBuffer(info.currentBuffer(), false, true).use { write(it.data()) }
    *///?}
}

internal inline fun <R> withPass(label: Supplier<String>, output: GpuTextureView, block: (RenderPass) -> R): R {
    val encoder = RenderSystem.getDevice().createCommandEncoder()
    //? if >=26.4 {
    /*return encoder.createRenderPass(label, RenderPassLayouts.COLOR_ONLY, output, Optional.empty()).use { block(it) }
    *///?} else if >=26.2 {
    return encoder.createRenderPass(label, output, Optional.empty()).use { block(it) }
    //?} else {
    /*return encoder.createRenderPass(label, output, OptionalInt.empty()).use { block(it) }
    *///?}
}

/** Check [dualOutputAvailable] first. */
internal inline fun <R> withDualPass(label: Supplier<String>, first: GpuTextureView, second: GpuTextureView, block: (RenderPass) -> R): R {
    val encoder = RenderSystem.getDevice().createCommandEncoder()
    //? if >=26.4 {
    /*val descriptor = RenderPassDescriptor.builder(label, dualColorLayout)
    descriptor.withAttachmentDontLoad(first)
    descriptor.withAttachmentDontLoad(second)
    return encoder.createRenderPass(descriptor.build()).use { block(it) }
    *///?} else if >=26.3 {
    return encoder.createRenderPass(RenderPassDescriptor.builder(label).withColorAttachment(first).withColorAttachment(second).build()).use { block(it) }
    //?} else if >=26.2 {
    /*val area = RenderPass.RenderArea(0, 0, first.getWidth(0), first.getHeight(0))
    return encoder.createRenderPass(RenderPassDescriptor.create(label).withColorAttachment(first).withColorAttachment(second).withRenderArea(area)).use { block(it) }
    *///?} else {
    /*return encoder.createRenderPass(label, first, OptionalInt.empty()).use { pass ->
        attachScreenOutput(second)
        try {
            block(pass)
        } finally {
            detachScreenOutput()
        }
    }
    *///?}
}

internal inline fun <R> withHalfFloatPass(label: Supplier<String>, output: GpuTextureView, block: (RenderPass) -> R): R {
    //? if >=26.4 {
    /*return RenderSystem.getDevice().createCommandEncoder().createRenderPass(label, halfFloatLayout, output, Optional.empty()).use { block(it) }
    *///?} else {
    return withPass(label, output, block)
    //?}
}

internal fun RenderPass.bindPipeline(pipeline: RenderPipeline) {
    //? if >=26.4 {
    /*setPipeline(RenderSystem.getCompiledPipeline(pipeline, activeSubpass()))
    *///?} else if >=26.3 {
    setPipeline(RenderSystem.getCompiledPipeline(pipeline))
    //?} else {
    /*setPipeline(pipeline)
    *///?}
}

internal fun RenderPass.bindSampler(name: String, view: GpuTextureView, filterMode: FilterMode) {
    //? if >=26.3 {
    setUniform(name, view, RenderSystem.getSamplerCache().getClampToEdge(filterMode))
    //?} else {
    /*bindTexture(name, view, RenderSystem.getSamplerCache().getClampToEdge(filterMode))
    *///?}
}

internal fun RenderPass.drawTriangle() {
    //? if >=26.2 {
    draw(3, 1, 0, 0)
    //?} else {
    /*draw(0, 3)
    *///?}
}

internal fun applyGlSamplerLodBias(sampler: GpuSampler, bias: Float) {
    if (VulkanAccess.isVulkan) return
    val accessor = sampler as? GlSamplerAccessor ?: return
    GL33C.glSamplerParameterf(accessor.`resowolution$id`(), GL14C.GL_TEXTURE_LOD_BIAS, bias)
}

private var vulkanMaxLodBias = Float.NaN

// Vulkan requires the bias within `maxSamplerLodBias`; OpenGL clamps on its own.
internal fun clampSamplerLodBias(bias: Float): Float {
    //? if >=26.2 {
    if (vulkanMaxLodBias.isNaN()) {
        val device = (RenderSystem.tryGetDevice() as? GpuDeviceAccessor)?.`resowolution$backend`() as? VulkanDevice ?: return bias
        MemoryStack.stackPush().use { stack ->
            val properties = VkPhysicalDeviceProperties.malloc(stack)
            VK10.vkGetPhysicalDeviceProperties(device.vkDevice().physicalDevice, properties)
            vulkanMaxLodBias = properties.limits().maxSamplerLodBias()
        }
    }
    return bias.coerceIn(-vulkanMaxLodBias, vulkanMaxLodBias)
    //?} else {
    /*return bias
    *///?}
}
//?}
