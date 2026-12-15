package dev.deftu.resowolution.temporal

class VulkanImage {
    var image = 0L
        private set
    var view = 0L
        private set
    var format = 0
        private set
    var width = 0
        private set
    var height = 0
        private set
    var layout = 0
        private set

    fun set(image: Long, view: Long, format: Int, width: Int, height: Int, layout: Int) {
        this.image = image
        this.view = view
        this.format = format
        this.width = width
        this.height = height
        this.layout = layout
    }

    fun matches(other: VulkanImage): Boolean = width == other.width && height == other.height
}
