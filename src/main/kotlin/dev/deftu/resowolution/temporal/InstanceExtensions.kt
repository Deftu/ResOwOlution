package dev.deftu.resowolution.temporal

//? if =1.21.11 || <1.21 {
/*import org.lwjgl.PointerBuffer
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.VK10
import org.lwjgl.vulkan.VkExtensionProperties

internal object InstanceExtensions {
    fun names(pointers: PointerBuffer?): MutableSet<String> {
        val names = LinkedHashSet<String>()
        if (pointers != null) {
            for (index in pointers.position() until pointers.limit()) {
                names.add(pointers.getStringUTF8(index))
            }
        }

        return names
    }

    fun available(): Set<String> {
        MemoryStack.stackPush().use { stack ->
            val count = stack.mallocInt(1)
            if (VK10.vkEnumerateInstanceExtensionProperties(null as String?, count, null) != VK10.VK_SUCCESS) return emptySet()
            val properties = VkExtensionProperties.malloc(count.get(0), stack)
            if (VK10.vkEnumerateInstanceExtensionProperties(null as String?, count, properties) != VK10.VK_SUCCESS) return emptySet()
            return properties.map { it.extensionNameString() }.toSet()
        }
    }
}
*///?}
