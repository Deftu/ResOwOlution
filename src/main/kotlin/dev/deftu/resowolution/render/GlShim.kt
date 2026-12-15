package dev.deftu.resowolution.render

//? if <1.21.11 {
/*import java.nio.FloatBuffer
import net.minecraft.client.Minecraft
import org.lwjgl.BufferUtils
import org.lwjgl.opengl.GL11
import org.lwjgl.opengl.GL13
import org.lwjgl.opengl.GL20
import org.lwjgl.opengl.GL30

//? if >=1.21 {
import com.mojang.blaze3d.platform.GlStateManager
import net.minecraft.client.renderer.texture.TextureAtlas
import org.lwjgl.opengl.GL14
//?} else {
/^import java.nio.ByteBuffer
import net.minecraft.client.render.texture.TextureAtlas
import net.minecraft.client.render.platform.GLX
import net.minecraft.client.render.platform.GlStateManager
import org.lwjgl.opengl.GL12
import org.lwjgl.opengl.GL14
import org.lwjgl.opengl.GLContext
^///?}

internal object GlShim {
    //? if >=1.21 {
    private const val VERTEX_SOURCE = """#version 150

out vec2 texCoord;

void main() {
    vec2 uv = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
    gl_Position = vec4(uv * 2.0 - 1.0, 0.0, 1.0);
    texCoord = uv;
}
"""
    private var vertexArray = 0
    //?} else {
    /^private const val VERTEX_SOURCE = """#version 120

varying vec2 texCoord;

void main() {
    gl_Position = gl_Vertex;
    texCoord = gl_MultiTexCoord0.xy;
}
"""
    private val viewportQuery = BufferUtils.createIntBuffer(16)
    ^///?}
    private val bothColorBuffers = BufferUtils.createIntBuffer(2).apply {
        put(GL30.GL_COLOR_ATTACHMENT0)
        put(GL30.GL_COLOR_ATTACHMENT1)
        flip()
    }

    fun attachScreenColor(texture: Int) {
        attachSecondColor(texture)
        GL20.glDrawBuffers(bothColorBuffers)
    }

    fun detachScreenColor() {
        GL20.glDrawBuffers(GL30.GL_COLOR_ATTACHMENT0)
        attachSecondColor(0)
    }

    fun fragmentSource(path: String, defines: List<String>): String {
        val source = GlShim::class.java.getResourceAsStream(path)!!.use { it.readBytes().decodeToString() }
        val lines = source.lines().toMutableList()
        //? if <1.21 {
        /^for (i in lines.indices) lines[i] = glsl120Line(lines[i])
        ^///?}
        lines.addAll(lines.indexOfFirst { it.startsWith("#version") } + 1, defines)
        return lines.joinToString("\n")
    }

    fun link(fragmentSource: String): Int {
        val vertex = compile(GL20.GL_VERTEX_SHADER, VERTEX_SOURCE)
        val fragment = compile(GL20.GL_FRAGMENT_SHADER, fragmentSource)
        val program = GL20.glCreateProgram()
        GL20.glAttachShader(program, vertex)
        GL20.glAttachShader(program, fragment)
        //? if >=1.21 {
        GL30.glBindFragDataLocation(program, 0, "fragColor")
        GL30.glBindFragDataLocation(program, 1, "screenColor")
        //?}
        GL20.glLinkProgram(program)
        GL20.glDeleteShader(vertex)
        GL20.glDeleteShader(fragment)
        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            val log = GL20.glGetProgramInfoLog(program, 4096)
            GL20.glDeleteProgram(program)
            error(log)
        }
        return program
    }

    private fun compile(type: Int, source: String): Int {
        val shader = GL20.glCreateShader(type)
        GL20.glShaderSource(shader, source)
        GL20.glCompileShader(shader)
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            val log = GL20.glGetShaderInfoLog(shader, 4096)
            GL20.glDeleteShader(shader)
            error(log)
        }
        return shader
    }

    fun texParameter(name: Int, value: Int) = GL11.glTexParameteri(GL11.GL_TEXTURE_2D, name, value)

    fun setFilter(filter: Int) {
        texParameter(GL11.GL_TEXTURE_MIN_FILTER, filter)
        texParameter(GL11.GL_TEXTURE_MAG_FILTER, filter)
    }

    fun setTextureLodBias(texture: Int, bias: Float) {
        val previous = previousBinding()
        bindTexture(texture)
        GL11.glTexParameterf(GL11.GL_TEXTURE_2D, GL14.GL_TEXTURE_LOD_BIAS, bias)
        bindTexture(previous)
    }

    fun beginTexturedState() {
        beginState()
        activeTexture(GL13.GL_TEXTURE0)
        //? if <1.21 {
        /^GlStateManager.enableTexture()
        ^///?}
    }

    //? if >=1.21 {
    fun previousBinding(): Int = 0

    fun activeTexture(unit: Int) = GlStateManager._activeTexture(unit)

    fun bindTexture(texture: Int) = GlStateManager._bindTexture(texture)

    fun blockAtlasTexture(): Int = Minecraft.getInstance().textureManager.getTexture(TextureAtlas.LOCATION_BLOCKS).id

    fun genTexture(): Int = GlStateManager._genTexture()

    fun deleteTexture(texture: Int) = GlStateManager._deleteTexture(texture)

    fun allocateHalfFloat(width: Int, height: Int) =
        GlStateManager._texImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA16F, width, height, 0, GL11.GL_RGBA, GL11.GL_FLOAT, null)

    fun supportsHalfFloatTargets(): Boolean = true

    fun genFramebuffer(): Int = GlStateManager.glGenFramebuffers()

    fun deleteFramebuffer(framebuffer: Int) = GlStateManager._glDeleteFramebuffers(framebuffer)

    fun bindFramebuffer(framebuffer: Int) = GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebuffer)

    fun attachColor(texture: Int) =
        GlStateManager._glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0)

    private fun attachSecondColor(texture: Int) =
        GlStateManager._glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT1, GL11.GL_TEXTURE_2D, texture, 0)

    fun framebufferComplete(): Boolean = GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) == GL30.GL_FRAMEBUFFER_COMPLETE

    fun saveViewport(into: IntArray) {
        into[0] = GlStateManager.Viewport.x()
        into[1] = GlStateManager.Viewport.y()
        into[2] = GlStateManager.Viewport.width()
        into[3] = GlStateManager.Viewport.height()
    }

    fun setViewport(x: Int, y: Int, width: Int, height: Int) = GlStateManager._viewport(x, y, width, height)

    fun uniformMatrix4(location: Int, values: FloatBuffer) = GL20.glUniformMatrix4fv(location, false, values)

    fun uniform4(location: Int, values: FloatBuffer) = GL20.glUniform4fv(location, values)

    fun beginState() {
        GlStateManager._disableDepthTest()
        GlStateManager._depthMask(false)
        GlStateManager._disableBlend()
    }

    fun endState() {
        GlStateManager._depthMask(true)
    }

    fun drawFullscreen() {
        if (vertexArray == 0) vertexArray = GL30.glGenVertexArrays()
        // Vanilla and other mods cache VAO bindings without exposing them, so the bound array is queried and restored.
        val previousVertexArray = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING)
        GL30.glBindVertexArray(vertexArray)
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3)
        GL30.glBindVertexArray(previousVertexArray)
    }
    //?} else {
    /^// 1.8.9's GlStateManager doesn't expose its texture binding cache.
    fun previousBinding(): Int = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D)

    fun activeTexture(unit: Int) = GlStateManager.activeTexture(unit)

    fun bindTexture(texture: Int) = GlStateManager.bindTexture(texture)

    fun blockAtlasTexture(): Int = Minecraft.getInstance().textureManager.get(TextureAtlas.BLOCKS_LOCATION)?.glId ?: 0

    fun genTexture(): Int = GlStateManager.genTextures()

    fun deleteTexture(texture: Int) = GlStateManager.deleteTextures(texture)

    fun allocateHalfFloat(width: Int, height: Int) =
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA16F, width, height, 0, GL11.GL_RGBA, GL11.GL_FLOAT, null as ByteBuffer?)

    fun allocateDepth24(width: Int, height: Int) {
        setFilter(GL11.GL_NEAREST)
        texParameter(GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE)
        texParameter(GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE)
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL14.GL_DEPTH_COMPONENT24, width, height, 0, GL11.GL_DEPTH_COMPONENT, GL11.GL_UNSIGNED_INT, null as ByteBuffer?)
    }

    fun supportsHalfFloatTargets(): Boolean {
        val capabilities = GLContext.getCapabilities()
        return capabilities.OpenGL30 || capabilities.GL_ARB_texture_float
    }

    fun genFramebuffer(): Int = GLX.genFramebuffers()

    fun deleteFramebuffer(framebuffer: Int) = GLX.deleteFramebuffers(framebuffer)

    fun bindFramebuffer(framebuffer: Int) = GLX.bindFramebuffer(GLX.GL_FRAMEBUFFER, framebuffer)

    fun attachColor(texture: Int) = GLX.framebufferTexture2D(GLX.GL_FRAMEBUFFER, GLX.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0)

    private fun attachSecondColor(texture: Int) =
        GLX.framebufferTexture2D(GLX.GL_FRAMEBUFFER, GLX.GL_COLOR_ATTACHMENT0 + 1, GL11.GL_TEXTURE_2D, texture, 0)

    fun framebufferComplete(): Boolean = GLX.checkFramebufferStatus(GLX.GL_FRAMEBUFFER) == GLX.GL_FRAMEBUFFER_COMPLETE

    fun saveViewport(into: IntArray) {
        viewportQuery.clear()
        GL11.glGetInteger(GL11.GL_VIEWPORT, viewportQuery)
        for (i in 0 until 4) into[i] = viewportQuery.get(i)
    }

    fun setViewport(x: Int, y: Int, width: Int, height: Int) = GlStateManager.viewport(x, y, width, height)

    fun uniformMatrix4(location: Int, values: FloatBuffer) = GL20.glUniformMatrix4(location, false, values)

    fun uniform4(location: Int, values: FloatBuffer) = GL20.glUniform4(location, values)

    fun beginState() {
        GlStateManager.disableDepthTest()
        GlStateManager.depthMask(false)
        GlStateManager.disableBlend()
        GlStateManager.disableAlphaTest()
    }

    fun endState() {
        GlStateManager.depthMask(true)
        GlStateManager.enableDepthTest()
        GlStateManager.enableAlphaTest()
    }

    fun drawFullscreen() {
        GlStateManager.matrixMode(GL11.GL_PROJECTION)
        GlStateManager.pushMatrix()
        GlStateManager.loadIdentity()
        GlStateManager.matrixMode(GL11.GL_MODELVIEW)
        GlStateManager.pushMatrix()
        GlStateManager.loadIdentity()
        GL11.glBegin(GL11.GL_QUADS)
        GL11.glTexCoord2f(0f, 0f); GL11.glVertex2f(-1f, -1f)
        GL11.glTexCoord2f(1f, 0f); GL11.glVertex2f(1f, -1f)
        GL11.glTexCoord2f(1f, 1f); GL11.glVertex2f(1f, 1f)
        GL11.glTexCoord2f(0f, 1f); GL11.glVertex2f(-1f, 1f)
        GL11.glEnd()
        GlStateManager.popMatrix()
        GlStateManager.matrixMode(GL11.GL_PROJECTION)
        GlStateManager.popMatrix()
        GlStateManager.matrixMode(GL11.GL_MODELVIEW)
    }

    private fun glsl120Line(line: String): String = when {
        line.startsWith("#version") -> "#version 120"
        line == "in vec2 texCoord;" -> "varying vec2 texCoord;\nuniform vec2 InSize;"
        line == "out vec4 fragColor;" -> "#define fragColor gl_FragData[0]"
        line == "out vec4 screenColor;" -> "#define screenColor gl_FragData[1]"
        line.startsWith("#define SAMPLE") -> "#define SAMPLE(uv) texture2D(InSampler, uv)"
        line.startsWith("#define SOURCE_SIZE") -> "#define SOURCE_SIZE InSize"
        line.startsWith("#define TEX(") -> "#define TEX(s, uv) texture2D(s, uv)"
        else -> line
    }
    ^///?}
}
*///?}
