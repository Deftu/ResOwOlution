package dev.deftu.resowolution.render

//? if <1.21.11 {
/*import dev.deftu.resowolution.ResOwOlution
import dev.deftu.resowolution.render.EntityMotionPass.VARIANTS
import dev.deftu.resowolution.render.EntityMotionPass.VARIANT_COLOR
import dev.deftu.resowolution.render.EntityMotionPass.VARIANT_MASK
import dev.deftu.resowolution.render.EntityMotionPass.failed
import dev.deftu.resowolution.render.EntityMotionPass.scissorHeight
import dev.deftu.resowolution.render.EntityMotionPass.scissorWidth
import dev.deftu.resowolution.render.EntityMotionPass.scissorX
import dev.deftu.resowolution.render.EntityMotionPass.scissorY
import dev.deftu.resowolution.render.EntityMotionPass.writeInfo
import dev.deftu.resowolution.temporal.EntityMotionMath
import org.lwjgl.BufferUtils
import org.lwjgl.opengl.GL11
import org.lwjgl.opengl.GL12
import org.lwjgl.opengl.GL13
import org.lwjgl.opengl.GL20
import org.lwjgl.opengl.GL30

//? if >=1.21 {
import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.platform.GlStateManager
//?} else {
/^import net.minecraft.client.render.pipeline.RenderTarget
^///?}

internal object GlEntityMotionPass {
    private const val SHADER_PATH = "/assets/resowolution/shaders/core/entity_motion_legacy.fsh"
    private const val MAX_ENTITIES_DEFINE = "#define MAX_ENTITIES ${EntityMotionMath.MAX_RECORDS_LEGACY}"
    private val UNIFORM_NAMES = arrayOf(
        "DepthSampler", "PreEntityDepthSampler", "SceneColorSampler", "ReferenceColorSampler",
        "InvViewProj", "PrevViewProj", "RenderSize", "Jitter", "Count", "MotionSignY", "TagCount", "ReactiveCount", "ActiveRect", "Entities",
    )
    private const val DEPTH_SAMPLER = 0
    private const val PRE_ENTITY_DEPTH_SAMPLER = 1
    private const val SCENE_COLOR_SAMPLER = 2
    private const val REFERENCE_COLOR_SAMPLER = 3
    private const val FIRST_INFO_UNIFORM = 4

    private val programs = IntArray(VARIANTS)
    private val locations = Array(VARIANTS) { IntArray(UNIFORM_NAMES.size) }
    private val matrix = BufferUtils.createFloatBuffer(16)
    private val entities = BufferUtils.createFloatBuffer(EntityMotionMath.MAX_RECORDS_LEGACY * EntityMotionMath.RECORD_FLOATS)
    private val savedViewport = IntArray(4)
    private var uniforms = locations[0]
    private var nextUniform = 0
    private var previousFramebuffer = 0
    private var previousProgram = 0
    private var texture = 0
    private var framebuffer = 0
    private var textureWidth = 0
    private var textureHeight = 0
    private var unsupported = false

    internal fun available(): Boolean {
        //? if >=1.21 {
        return !unsupported
        //?} else {
        /^return !unsupported && GlUpscaler.sceneDepthTexture != 0
        ^///?}
    }

    internal fun isBuilt(variant: Int): Boolean = programs[variant] != 0

    internal fun build(variant: Int) {
        val defines = ArrayList<String>(3)
        defines += MAX_ENTITIES_DEFINE
        if (variant and VARIANT_MASK != 0) defines += "#define ENTITY_MASK"
        if (variant and VARIANT_COLOR != 0) defines += "#define COLOR_REACTIVE"
        val program = GlShim.link(GlShim.fragmentSource(SHADER_PATH, defines))
        for (i in UNIFORM_NAMES.indices) locations[variant][i] = GL20.glGetUniformLocation(program, UNIFORM_NAMES[i])
        programs[variant] = program
    }

    internal fun outputTexture(): TextureHandle = texture

    internal fun bindTarget(scaled: RenderTarget, variant: Int, preEntityDepth: OptionalTexture, referenceColor: OptionalTexture): Boolean {
        val width = scaled.width
        val height = scaled.height
        previousFramebuffer = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING)
        GlShim.saveViewport(savedViewport)
        if (!output(width, height)) {
            GlShim.bindFramebuffer(previousFramebuffer)
            return false
        }

        GlShim.bindFramebuffer(framebuffer)
        GlShim.setViewport(0, 0, width, height)
        previousProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM)
        GlShim.beginState()
        if (variant and VARIANT_COLOR != 0) {
            bindInput(GL13.GL_TEXTURE2, scaled.colorTextureId)
            bindInput(GL13.GL_TEXTURE3, referenceColor)
        }
        if (variant and VARIANT_MASK != 0) bindInput(GL13.GL_TEXTURE1, preEntityDepth)
        //? if >=1.21 {
        bindInput(GL13.GL_TEXTURE0, scaled.depthTextureId)
        //?} else {
        /^bindInput(GL13.GL_TEXTURE0, GlUpscaler.sceneDepthTexture)
        ^///?}

        uniforms = locations[variant]
        GL20.glUseProgram(programs[variant])
        GL20.glUniform1i(uniforms[DEPTH_SAMPLER], 0)
        if (variant and VARIANT_MASK != 0) GL20.glUniform1i(uniforms[PRE_ENTITY_DEPTH_SAMPLER], 1)
        if (variant and VARIANT_COLOR != 0) {
            GL20.glUniform1i(uniforms[SCENE_COLOR_SAMPLER], 2)
            GL20.glUniform1i(uniforms[REFERENCE_COLOR_SAMPLER], 3)
        }
        nextUniform = FIRST_INFO_UNIFORM
        return true
    }

    internal fun uploadInfo(width: Int, height: Int, records: FloatArray, entities: Int, nameTags: Int, reactive: Int) =
        writeInfo(width, height, records, entities, nameTags, reactive)

    internal fun draw(variant: Int) {
        //? if >=1.21 {
        GlStateManager._scissorBox(scissorX(), scissorY(), scissorWidth(), scissorHeight())
        GlStateManager._enableScissorTest()
        GlShim.drawFullscreen()
        GlStateManager._disableScissorTest()
        //?} else {
        /^// 1.8.9's GlStateManager doesn't track the scissor test.
        GL11.glScissor(scissorX(), scissorY(), scissorWidth(), scissorHeight())
        GL11.glEnable(GL11.GL_SCISSOR_TEST)
        GlShim.drawFullscreen()
        GL11.glDisable(GL11.GL_SCISSOR_TEST)
        ^///?}
        GL20.glUseProgram(previousProgram)
        if (variant and VARIANT_COLOR != 0) {
            unbindInput(GL13.GL_TEXTURE3)
            unbindInput(GL13.GL_TEXTURE2)
        }
        if (variant and VARIANT_MASK != 0) unbindInput(GL13.GL_TEXTURE1)
        GlShim.activeTexture(GL13.GL_TEXTURE0)
        GlShim.bindTexture(0)
        GlShim.endState()
        GlShim.bindFramebuffer(previousFramebuffer)
        GlShim.setViewport(savedViewport[0], savedViewport[1], savedViewport[2], savedViewport[3])
    }

    private fun unbindInput(unit: Int) {
        GlShim.activeTexture(unit)
        GlShim.bindTexture(0)
    }

    private fun bindInput(unit: Int, texture: Int) {
        GlShim.activeTexture(unit)
        GlShim.bindTexture(texture)
        GlShim.setFilter(GL11.GL_NEAREST)
    }

    internal fun putMatrix(values: FloatArray) {
        matrix.clear()
        matrix.put(values).flip()
        GlShim.uniformMatrix4(uniforms[nextUniform++], matrix)
    }

    internal fun putVec2(x: Float, y: Float) {
        GL20.glUniform2f(uniforms[nextUniform++], x, y)
    }

    internal fun putInt(value: Int) {
        GL20.glUniform1i(uniforms[nextUniform++], value)
    }

    internal fun putVec4(x: Float, y: Float, z: Float, w: Float) {
        GL20.glUniform4f(uniforms[nextUniform++], x, y, z, w)
    }

    internal fun putFloat(value: Float) {
        GL20.glUniform1f(uniforms[nextUniform++], value)
    }

    internal fun putRecords(records: FloatArray, drawn: Int) {
        entities.clear()
        entities.put(records, 0, drawn * EntityMotionMath.RECORD_FLOATS).flip()
        GlShim.uniform4(uniforms[nextUniform++], entities)
    }

    private fun output(width: Int, height: Int): Boolean {
        if (texture != 0 && textureWidth == width && textureHeight == height) return true
        if (!GlShim.supportsHalfFloatTargets()) {
            disable("this GPU driver has no half-float render targets")
            return false
        }

        if (texture == 0) texture = GlShim.genTexture()
        GlShim.activeTexture(GL13.GL_TEXTURE0)
        GlShim.bindTexture(texture)
        GlShim.setFilter(GL11.GL_NEAREST)
        GlShim.texParameter(GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE)
        GlShim.texParameter(GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE)
        GlShim.allocateHalfFloat(width, height)
        GlShim.bindTexture(0)
        if (framebuffer == 0) framebuffer = GlShim.genFramebuffer()
        GlShim.bindFramebuffer(framebuffer)
        GlShim.attachColor(texture)
        if (!GlShim.framebufferComplete()) {
            disable("the half-float render target is incomplete")
            return false
        }

        textureWidth = width
        textureHeight = height
        return true
    }

    private fun disable(reason: String) {
        unsupported = true
        releaseOutput()
        ResOwOlution.LOGGER.warn("Entity motion is off: {}", reason)
    }

    internal fun releaseResources() {
        for (i in programs.indices) {
            if (programs[i] != 0) GL20.glDeleteProgram(programs[i])
            programs[i] = 0
            failed[i] = false
        }
        releaseOutput()
    }

    private fun releaseOutput() {
        if (framebuffer != 0) GlShim.deleteFramebuffer(framebuffer)
        if (texture != 0) GlShim.deleteTexture(texture)
        framebuffer = 0
        texture = 0
        textureWidth = 0
        textureHeight = 0
    }
}
*///?}
