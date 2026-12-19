package dev.deftu.resowolution.compat

import dev.deftu.resowolution.ResOwOlution
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import net.fabricmc.loader.api.FabricLoader

object PolyNametagCompat {
    private const val CONFIG_CLASS = "org.polyfrost.polynametag.client.PolyNametagConfig"

    private val enabled: MethodHandle?
    private val background: MethodHandle?
    private val paddingX: MethodHandle?
    private val paddingY: MethodHandle?

    init {
        var enabledHandle: MethodHandle? = null
        var backgroundHandle: MethodHandle? = null
        var paddingXHandle: MethodHandle? = null
        var paddingYHandle: MethodHandle? = null
        if (FabricLoader.getInstance().isModLoaded("polynametag")) {
            try {
                val type = Class.forName(CONFIG_CLASS)
                val lookup = MethodHandles.publicLookup()
                val config = type.getField("INSTANCE").get(null)
                val bool = MethodType.methodType(Boolean::class.javaPrimitiveType)
                val float = MethodType.methodType(Float::class.javaPrimitiveType)
                enabledHandle = lookup.findStatic(type, "isEnabled", bool)
                backgroundHandle = lookup.findVirtual(type, "getBackground", bool).bindTo(config)
                paddingXHandle = lookup.findVirtual(type, "getPaddingX", float).bindTo(config)
                paddingYHandle = lookup.findVirtual(type, "getPaddingY", float).bindTo(config)
            } catch (e: ReflectiveOperationException) {
                ResOwOlution.LOGGER.warn("Couldn't read PolyNametag's settings, so its tag padding is ignored", e)
                enabledHandle = null
            }
        }

        enabled = enabledHandle
        background = backgroundHandle
        paddingX = paddingXHandle
        paddingY = paddingYHandle
    }

    var paddingXPixels = 0f
        private set

    var paddingYPixels = 0f
        private set

    @JvmStatic
    fun refresh() {
        val enabled = enabled ?: return
        val background = background ?: return
        val paddingX = paddingX ?: return
        val paddingY = paddingY ?: return
        val shown = enabled.invokeExact() as Boolean && background.invokeExact() as Boolean
        paddingXPixels = if (shown) paddingX.invokeExact() as Float else 0f
        paddingYPixels = if (shown) paddingY.invokeExact() as Float else 0f
    }
}
