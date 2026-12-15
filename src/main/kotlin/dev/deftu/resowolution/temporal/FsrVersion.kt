package dev.deftu.resowolution.temporal

// Saved configs store the entry order.
enum class FsrVersion(val variant: Int) {
    AUTO(0),
    FSR_4(1),
    FSR_3_1(2),
    FSR_2_3(3);

    val key: String = "resowolution.fsr_version." + name.lowercase()

    fun runsOn(builtIn: Boolean): Boolean = !builtIn || this != FSR_4

    fun available(builtIn: Boolean): FsrVersion = if (runsOn(builtIn)) this else AUTO
}
