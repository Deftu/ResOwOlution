package dev.deftu.resowolution.temporal

internal class FailureMemory {
    var message: String? = null
        private set

    private var provider = -1
    private var renderWidth = 0
    private var renderHeight = 0
    private var displayWidth = 0
    private var displayHeight = 0

    fun record(message: String, provider: Int, renderWidth: Int, renderHeight: Int, displayWidth: Int, displayHeight: Int) {
        this.message = message
        this.provider = provider
        this.renderWidth = renderWidth
        this.renderHeight = renderHeight
        this.displayWidth = displayWidth
        this.displayHeight = displayHeight
    }

    fun check(provider: Int, renderWidth: Int, renderHeight: Int, displayWidth: Int, displayHeight: Int): String? {
        if (message != null && (provider != this.provider || renderWidth != this.renderWidth || renderHeight != this.renderHeight ||
                displayWidth != this.displayWidth || displayHeight != this.displayHeight)
        ) {
            message = null
        }
        return message
    }

    fun clear() {
        message = null
    }
}
