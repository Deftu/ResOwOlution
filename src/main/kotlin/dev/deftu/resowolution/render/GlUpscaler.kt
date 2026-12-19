package dev.deftu.resowolution.render

//? if <1.21.11 {
/*import dev.deftu.resowolution.ResOwOlution
import org.lwjgl.BufferUtils
import org.lwjgl.opengl.GL11
import org.lwjgl.opengl.GL13
import org.lwjgl.opengl.GL20

//? if >=1.21 {
import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.platform.GlStateManager
//?} else {
/^import com.mojang.blaze3d.pipeline.RenderTarget
import net.minecraft.client.render.platform.GLX
^///?}

object GlUpscaler {
    private const val SHADER_DIRECTORY = "/assets/resowolution/shaders/core/"
    private const val TAAU_PATH = "${SHADER_DIRECTORY}taau_legacy.fsh"

    private const val UNIT_DEPTH = 1
    private const val UNIT_HISTORY = 2
    private const val UNIT_HAND_DEPTH = 3
    private const val UNIT_NO_HAND_DEPTH = 4
    private const val UNIT_OPAQUE_DEPTH = 5
    private const val UNIT_OBJECT_MOTION = 6
    private const val UNIT_REFERENCE_COLOR = 7

    private class PassProgram(val id: Int) {
        val inSampler = location(id, "InSampler")
        val outSize = location(id, "OutSize")
        val sharpness = location(id, "Sharpness")
        val inSize = location(id, "InSize")
    }

    private class TaauProgram(val id: Int) {
        val color = location(id, "ColorSampler")
        val depth = location(id, "DepthSampler")
        val history = location(id, "HistorySampler")
        val handDepth = location(id, "HandDepthSampler")
        val noHandDepth = location(id, "NoHandDepthSampler")
        val opaqueDepth = location(id, "OpaqueDepthSampler")
        val objectMotion = location(id, "ObjectMotionSampler")
        val referenceColor = location(id, "ReferenceColorSampler")
        val motionRect = location(id, "MotionRect")
        val renderSize = location(id, "RenderSize")
        val outSize = location(id, "OutSize")
        val jitter = location(id, "Jitter")
        val historyWeight = location(id, "HistoryWeight")
        val reprojection = location(id, "Reprojection")
    }

    private val programs = arrayOfNulls<PassProgram>(UpscalePass.SLOTS)
    private val scratch = ScratchTarget()
    private val uniforms = FloatArray(3)
    private var runnable = arrayOfNulls<PassProgram>(4)
    private var runnableLinear = BooleanArray(4)

    private val taauMatrix = BufferUtils.createFloatBuffer(16)
    private val taauPrograms = TaauVariantSelector(TaauPrograms, TaauFallback.DROP_MOTION)
    private val previousBindings = IntArray(UNIT_REFERENCE_COLOR + 1)

    fun draw(source: RenderTarget, destination: RenderTarget, passes: List<UpscalePass>, sharpness: Float) {
        if (runnable.size < passes.size) {
            runnable = arrayOfNulls(passes.size)
            runnableLinear = BooleanArray(passes.size)
        }

        var count = 0
        for (i in 0 until passes.size) {
            val pass = passes[i]
            val program = program(pass)
            if (program.id == 0) continue
            runnable[count] = program
            runnableLinear[count] = pass.linearSampling
            count++
        }
        if (count == 0) return

        val width = destination.width
        val height = destination.height
        UpscaleProgram.writeUniforms(uniforms, width, height, sharpness)

        // 1.21.1 caches the last bound program and 1.8.9 draws fixed-function afterwards, so the caller's program must be restored.
        val previousProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM)
        scratch.runChain(source, destination, count) { input, output, i ->
            drawPass(input, output, checkNotNull(runnable[i]), runnableLinear[i])
        }
        GL20.glUseProgram(previousProgram)
    }

    // Takes every input of one TAA draw.
    @Suppress("LongParameterList")
    fun drawTaau(
        scaled: RenderTarget,
        depth: Int,
        history: RenderTarget,
        output: RenderTarget,
        reprojection: FloatArray,
        jitterX: Float,
        jitterY: Float,
        historyWeight: Float,
        fastHistory: Boolean,
        screen: RenderTarget?,
        handMask: HandMask?,
        reactive: ReactiveMask?,
        objectMotion: ObjectMotion?,
        referenceColor: Int,
    ): Boolean {
        val screenTexture = if (screen != null && screen.colorTextureId > 0) screen.colorTextureId else 0
        val dual = screenTexture != 0
        val colorReactive = referenceColor != NO_TEXTURE
        val program = taauPrograms.select(handMask != null, reactive != null, objectMotion != null, objectMotion?.packed == true, fastHistory, dual, colorReactive) ?: return false
        val motion = if (taauPrograms.fellBack) null else objectMotion

        output.bindWrite(true)
        if (dual) GlShim.attachScreenColor(screenTexture)
        val previousProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM)
        GlShim.beginTexturedState()
        if (colorReactive) bindUnit(UNIT_REFERENCE_COLOR, referenceColor, GL11.GL_NEAREST)
        if (motion != null) bindUnit(UNIT_OBJECT_MOTION, motion.texture, GL11.GL_NEAREST)
        if (reactive != null) bindUnit(UNIT_OPAQUE_DEPTH, reactive.opaqueDepth, GL11.GL_NEAREST)
        if (handMask != null) {
            bindUnit(UNIT_NO_HAND_DEPTH, handMask.withoutHand, GL11.GL_NEAREST)
            bindUnit(UNIT_HAND_DEPTH, handMask.withHand, GL11.GL_NEAREST)
        }
        bindUnit(UNIT_HISTORY, history.colorTextureId, GL11.GL_LINEAR)
        //? if >=1.21 {
        val sceneDepth = scaled.depthTextureId
        //?} else {
        /^val sceneDepth = sceneDepthTexture
        ^///?}
        bindUnit(UNIT_DEPTH, if (depth == TaauUpscaler.SCENE_DEPTH) sceneDepth else depth, GL11.GL_NEAREST)
        GlShim.activeTexture(GL13.GL_TEXTURE0)
        GlShim.bindTexture(scaled.colorTextureId)
        GlShim.setFilter(GL11.GL_NEAREST)

        GL20.glUseProgram(program.id)
        GL20.glUniform1i(program.color, 0)
        GL20.glUniform1i(program.depth, UNIT_DEPTH)
        GL20.glUniform1i(program.history, UNIT_HISTORY)
        GL20.glUniform1i(program.handDepth, UNIT_HAND_DEPTH)
        GL20.glUniform1i(program.noHandDepth, UNIT_NO_HAND_DEPTH)
        GL20.glUniform1i(program.opaqueDepth, UNIT_OPAQUE_DEPTH)
        GL20.glUniform1i(program.objectMotion, UNIT_OBJECT_MOTION)
        GL20.glUniform1i(program.referenceColor, UNIT_REFERENCE_COLOR)
        if (motion != null) {
            val rect = motion.rect
            GL20.glUniform4f(program.motionRect, rect[0], rect[1], rect[2], rect[3])
        }
        GL20.glUniform2f(program.renderSize, scaled.width.toFloat(), scaled.height.toFloat())
        GL20.glUniform2f(program.outSize, output.width.toFloat(), output.height.toFloat())
        GL20.glUniform2f(program.jitter, jitterX, jitterY)
        GL20.glUniform1f(program.historyWeight, historyWeight)
        taauMatrix.clear()
        taauMatrix.put(reprojection).flip()
        GlShim.uniformMatrix4(program.reprojection, taauMatrix)

        GlShim.drawFullscreen()
        GL20.glUseProgram(previousProgram)
        if (dual) GlShim.detachScreenColor()

        if (motion != null) restoreUnit(UNIT_OBJECT_MOTION)
        if (colorReactive) restoreUnit(UNIT_REFERENCE_COLOR)
        if (reactive != null) restoreUnit(UNIT_OPAQUE_DEPTH)
        if (handMask != null) {
            restoreUnit(UNIT_NO_HAND_DEPTH)
            restoreUnit(UNIT_HAND_DEPTH)
        }
        restoreUnit(UNIT_HISTORY)
        restoreUnit(UNIT_DEPTH)
        GlShim.activeTexture(GL13.GL_TEXTURE0)
        GlShim.endState()
        return true
    }

    // Leaves [destination] bound.
    fun drawSplit(left: RenderTarget?, right: RenderTarget?, destination: RenderTarget, split: Int) {
        val pass = CompareView.STRETCH
        val program = program(pass)
        if (program.id == 0) return
        val width = destination.width
        val height = destination.height
        UpscaleProgram.writeUniforms(uniforms, width, height, 0f)
        val previousProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM)
        forEachSplitColumn(left, right, split, width) { source, x, columns -> drawColumns(source, destination, program, x, columns, height) }
        GL20.glUseProgram(previousProgram)
    }

    private fun drawColumns(source: RenderTarget, destination: RenderTarget, program: PassProgram, x: Int, width: Int, height: Int) {
        //? if >=1.21 {
        GlStateManager._scissorBox(x, 0, width, height)
        GlStateManager._enableScissorTest()
        drawPass(source, destination, program, linearSampling = true)
        GlStateManager._disableScissorTest()
        //?} else {
        /^// 1.8.9's GlStateManager doesn't track the scissor test.
        GL11.glScissor(x, 0, width, height)
        GL11.glEnable(GL11.GL_SCISSOR_TEST)
        drawPass(source, destination, program, linearSampling = true)
        GL11.glDisable(GL11.GL_SCISSOR_TEST)
        ^///?}
    }

    fun release() {
        for (i in programs.indices) {
            val program = programs[i]
            if (program != null && program.id != 0) GL20.glDeleteProgram(program.id)
            programs[i] = null
        }
        scratch.release()
    }

    fun releaseTaau() {
        taauPrograms.cache.release { GL20.glDeleteProgram(it.id) }
        //? if <1.21 {
        /^if (sceneDepthTexture != 0) GL11.glDeleteTextures(sceneDepthTexture)
        sceneDepthTexture = 0
        sceneDepthWidth = 0
        sceneDepthHeight = 0
        ^///?}
    }

    private fun drawPass(source: RenderTarget, destination: RenderTarget, program: PassProgram, linearSampling: Boolean) {
        destination.bindWrite(true)
        GlShim.beginTexturedState()
        GlShim.bindTexture(source.colorTextureId)
        GlShim.setFilter(if (linearSampling) GL11.GL_LINEAR else GL11.GL_NEAREST)

        GL20.glUseProgram(program.id)
        GL20.glUniform1i(program.inSampler, 0)
        GL20.glUniform2f(program.outSize, uniforms[0], uniforms[1])
        GL20.glUniform1f(program.sharpness, uniforms[2])
        GL20.glUniform2f(program.inSize, source.width.toFloat(), source.height.toFloat())
        GlShim.drawFullscreen()
        GlShim.endState()
    }

    private fun program(pass: UpscalePass): PassProgram = programs[pass.slot] ?: link(pass).also { programs[pass.slot] = it }

    private fun link(pass: UpscalePass): PassProgram {
        val id = runCatching { GlShim.link(GlShim.fragmentSource("$SHADER_DIRECTORY${pass.name}_legacy.fsh", UpscaleProgram.of(pass).defines.map { (name, value) -> "#define $name $value" })) }
            .onFailure { ResOwOlution.LOGGER.error("Couldn't compile the {} upscale shader", pass.name, it) }
            .getOrDefault(0)
        return PassProgram(id)
    }

    private object TaauPrograms : TaauVariantBuilder<TaauProgram> {
        override fun build(handMask: Boolean, reactive: Boolean, objectMotion: Boolean, packed: Boolean, fastHistory: Boolean, dual: Boolean, colorReactive: Boolean): TaauProgram {
            val defines = ArrayList<String>(8)
            TaauDefines.forEach(handMask, reactive, objectMotion, packed, fastHistory, dual, colorReactive) { defines.add("#define $it") }
            if (objectMotion && packed) defines.add(PackedMotion.DEFINE_LINE)
            return TaauProgram(GlShim.link(GlShim.fragmentSource(TAAU_PATH, defines)))
        }
    }

    private fun location(program: Int, name: String): Int = if (program == 0) -1 else GL20.glGetUniformLocation(program, name)

    private fun bindUnit(unit: Int, texture: Int, filter: Int) {
        GlShim.activeTexture(GL13.GL_TEXTURE0 + unit)
        previousBindings[unit] = GlShim.previousBinding()
        GlShim.bindTexture(texture)
        GlShim.setFilter(filter)
    }

    private fun restoreUnit(unit: Int) {
        GlShim.activeTexture(GL13.GL_TEXTURE0 + unit)
        GlShim.bindTexture(previousBindings[unit])
    }

    //? if <1.21 {
    /^var sceneDepthTexture = 0
        private set
    private var sceneDepthWidth = 0
    private var sceneDepthHeight = 0

    fun attachSceneDepth(target: RenderTarget): Boolean {
        if (target.depthBufferId < 0 && sceneDepthTexture != 0 && sceneDepthWidth == target.width && sceneDepthHeight == target.height) return false

        if (sceneDepthTexture == 0) sceneDepthTexture = GlShim.genTexture()
        GlShim.bindTexture(sceneDepthTexture)
        GlShim.allocateDepth24(target.width, target.height)
        GlShim.bindTexture(0)
        sceneDepthWidth = target.width
        sceneDepthHeight = target.height

        GlShim.bindFramebuffer(target.frameBufferId)
        GLX.framebufferTexture2D(GLX.GL_FRAMEBUFFER, GLX.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, sceneDepthTexture, 0)
        if (target.depthBufferId >= 0) {
            GLX.deleteRenderbuffers(target.depthBufferId)
            target.depthBufferId = -1
        }

        GlShim.bindFramebuffer(0)
        return true
    }
    ^///?}
}
*///?}
