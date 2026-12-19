package dev.deftu.resowolution.compat

import java.lang.reflect.Field

internal class IrisVersionFields private constructor(private val depth: Field, private val color: Field) {
    fun stamp(target: Any, version: Int) {
        depth.setInt(target, version)
        color.setInt(target, version)
    }

    companion object {
        private const val DEPTH_FIELD = "iris\$depthBufferVersion"
        private const val COLOR_FIELD = "iris\$colorBufferVersion"

        fun find(type: Class<*>): IrisVersionFields? {
            val depth = intField(type, DEPTH_FIELD) ?: return null
            val color = intField(type, COLOR_FIELD) ?: return null
            return IrisVersionFields(depth, color)
        }

        private fun intField(type: Class<*>, name: String): Field? {
            val field = type.declaredFields.firstOrNull { it.name == name && it.type == Int::class.javaPrimitiveType } ?: return null
            return try {
                field.isAccessible = true
                field
            } catch (_: RuntimeException) {
                null
            }
        }
    }
}
