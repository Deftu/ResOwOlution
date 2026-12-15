package dev.deftu.resowolution.render

import java.lang.reflect.Field
import java.lang.reflect.Modifier

class FieldSwapper(type: Class<*>) {
    private val fields: Array<Field> = type.declaredFields
        .filter { !Modifier.isStatic(it.modifiers) && !Modifier.isFinal(it.modifiers) }
        .onEach { it.isAccessible = true }
        .toTypedArray()

    private val kinds = IntArray(fields.size) { kindOf(fields[it].type) }

    fun swap(a: Any, b: Any) {
        for (i in fields.indices) {
            val field = fields[i]
            when (kinds[i]) {
                INT -> {
                    val value = field.getInt(a)
                    field.setInt(a, field.getInt(b))
                    field.setInt(b, value)
                }

                BOOLEAN -> {
                    val value = field.getBoolean(a)
                    field.setBoolean(a, field.getBoolean(b))
                    field.setBoolean(b, value)
                }

                FLOAT -> {
                    val value = field.getFloat(a)
                    field.setFloat(a, field.getFloat(b))
                    field.setFloat(b, value)
                }

                LONG -> {
                    val value = field.getLong(a)
                    field.setLong(a, field.getLong(b))
                    field.setLong(b, value)
                }

                DOUBLE -> {
                    val value = field.getDouble(a)
                    field.setDouble(a, field.getDouble(b))
                    field.setDouble(b, value)
                }

                BYTE -> {
                    val value = field.getByte(a)
                    field.setByte(a, field.getByte(b))
                    field.setByte(b, value)
                }

                SHORT -> {
                    val value = field.getShort(a)
                    field.setShort(a, field.getShort(b))
                    field.setShort(b, value)
                }

                CHAR -> {
                    val value = field.getChar(a)
                    field.setChar(a, field.getChar(b))
                    field.setChar(b, value)
                }

                else -> {
                    val value = field.get(a)
                    field.set(a, field.get(b))
                    field.set(b, value)
                }
            }
        }
    }

    private companion object {
        const val REFERENCE = 0
        const val INT = 1
        const val BOOLEAN = 2
        const val FLOAT = 3
        const val LONG = 4
        const val DOUBLE = 5
        const val BYTE = 6
        const val SHORT = 7
        const val CHAR = 8

        fun kindOf(type: Class<*>): Int = when (type) {
            Int::class.javaPrimitiveType -> INT
            Boolean::class.javaPrimitiveType -> BOOLEAN
            Float::class.javaPrimitiveType -> FLOAT
            Long::class.javaPrimitiveType -> LONG
            Double::class.javaPrimitiveType -> DOUBLE
            Byte::class.javaPrimitiveType -> BYTE
            Short::class.javaPrimitiveType -> SHORT
            Char::class.javaPrimitiveType -> CHAR
            else -> REFERENCE
        }
    }
}
