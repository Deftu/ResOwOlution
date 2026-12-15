package dev.deftu.resowolution.render

//? if >=26.3 {
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.renderpearl.api.commands.CommandEncoder
import com.mojang.renderpearl.api.commands.GpuQueryPool
//?} else if >=26.2 {
/*import com.mojang.blaze3d.systems.CommandEncoder
import com.mojang.blaze3d.systems.GpuQueryPool
import com.mojang.blaze3d.systems.RenderSystem
*///?} else {
/*import dev.deftu.resowolution.temporal.VulkanAccess
import org.lwjgl.opengl.GL15
import org.lwjgl.opengl.GL33
//? if >=1.21 {
import org.lwjgl.opengl.GL
//?} else {
/^import org.lwjgl.opengl.GLContext
^///?}
*///?}

internal class TimestampQueries(private val slots: Int) {
    var failed = false
        private set
    var nanosPerTick = 1.0
        private set
    //? if >=26.2 {
    private var queries: GpuQueryPool? = null
    private var encoder: CommandEncoder? = null
    //?} else {
    /*private var queries: IntArray? = null
    *///?}

    fun ensure(): Boolean {
        if (failed) return false
        if (queries != null) return true
        try {
            //? if >=26.2 {
            val device = RenderSystem.getDevice()
            nanosPerTick = device.deviceInfo.timestampPeriod().toDouble()
            encoder = device.createCommandEncoder()
            queries = device.createTimestampQueryPool(slots * 2)
            //?} else {
            /*if (!VulkanAccess.isVulkan && timerQueriesSupported()) {
                queries = IntArray(slots * 2) { GL15.glGenQueries() }
            }
            *///?}
        } catch (_: Throwable) {
            queries = null
        }

        failed = queries == null
        return !failed
    }

    fun writeStart(slot: Int) = write(slot * 2)

    fun writeEnd(slot: Int) = write(slot * 2 + 1)

    /** [NOT_READY] until both timestamps are available, otherwise end minus start in device ticks. */
    fun elapsedTicks(slot: Int): Long {
        val start = result(slot * 2)
        if (start < 0) return NOT_READY
        val end = result(slot * 2 + 1)
        if (end < 0) return NOT_READY
        return end - start
    }

    fun release() {
        val pool = queries ?: return
        //? if >=26.2 {
        pool.close()
        encoder = null
        //?} else {
        /*for (id in pool) GL15.glDeleteQueries(id)
        *///?}
        queries = null
    }

    private fun write(index: Int) {
        val pool = queries ?: return
        //? if >=26.2 {
        encoder?.writeTimestamp(pool, index)
        //?} else {
        /*GL33.glQueryCounter(pool[index], GL_TIMESTAMP)
        *///?}
    }

    private fun result(index: Int): Long {
        val pool = queries ?: return -1L
        //? if >=26.2 {
        val value = pool.getValue(index)
        return if (value.isPresent) value.asLong else -1L
        //?} else {
        /*val id = pool[index]
        if (GL15.glGetQueryObjecti(id, GL_QUERY_RESULT_AVAILABLE) == 0) return -1L
        return GL33.glGetQueryObjecti64(id, GL_QUERY_RESULT)
        *///?}
    }

    //? if <26.2 {
    /*private fun timerQueriesSupported(): Boolean {
        //? if >=1.21 {
        val caps = GL.getCapabilities()
        //?} else {
        /^val caps = GLContext.getCapabilities()
        ^///?}
        return caps.OpenGL33 || caps.GL_ARB_timer_query
    }
    *///?}

    companion object {
        const val NOT_READY = Long.MIN_VALUE
        //? if <26.2 {
        /*private const val GL_QUERY_RESULT = 0x8866
        private const val GL_QUERY_RESULT_AVAILABLE = 0x8867
        private const val GL_TIMESTAMP = 0x8E28
        *///?}
    }
}
