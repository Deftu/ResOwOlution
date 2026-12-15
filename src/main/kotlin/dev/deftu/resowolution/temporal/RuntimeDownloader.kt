package dev.deftu.resowolution.temporal

object RuntimeDownloader {
    private const val WINDOWS = "windows-x64"
    private const val LINUX = "linux-x64"
    private const val FSR_BASE =
        "https://raw.githubusercontent.com/GPUOpen-LibrariesAndSDKs/FidelityFX-SDK/7539ae8b6568ad29ed78a753404351daf3b5cca7/Kits/FidelityFX/signedbin"

    internal val SPECS: Map<Int, RuntimeSpec> = mapOf(
        NativeBridge.PROVIDER_FSR to RuntimeSpec(
            directory = "fsr",
            displayName = "FSR",
            sources = listOf(
                RuntimeSource.Direct(
                    "$FSR_BASE/amd_fidelityfx_loader_vk.dll",
                    RuntimeFile("amd_fidelityfx_loader_vk.dll", 39_184, "38a56a01fb3565c0757d9f5c1e4e69de4b65e5f2e5769b323b200dc1f142bab9"),
                ),
                RuntimeSource.Direct(
                    "$FSR_BASE/amd_fidelityfx_upscaler_vk.dll",
                    RuntimeFile("amd_fidelityfx_upscaler_vk.dll", 36_135_696, "4a7e895af6e0b615d40a84d59eb8c2b1054ad91cdd0c739567940270d51bdab7"),
                ),
            ),
        ),
        NativeBridge.PROVIDER_XESS to RuntimeSpec(
            directory = "xess",
            displayName = "XeSS",
            sources = listOf(
                RuntimeSource.Archive(
                    url = "https://github.com/intel/xess/releases/download/v3.0.2/XeSS_SDK_3.0.2.zip",
                    size = 76_839_749,
                    sha256 = "88b8a373f30e33f3558a77a93e634f11b8132fc3047ea1a8edeead32b8471990",
                    entries = mapOf(
                        "bin/libxess.dll" to RuntimeFile("libxess.dll", 77_795_704, "251659dd84a3e84de67c886a4186e01f3eca49b00641906fe38bb6b807e5d5b7"),
                        "LICENSE.txt" to RuntimeFile("LICENSE.txt", 4_194, "784be42c39a4a4d03cf85d88e15e59d75828fca773ce45b8dbfffbd7eaf208df", required = false),
                    ),
                ),
            ),
        ),
        NativeBridge.PROVIDER_DLSS to RuntimeSpec(
            directory = "dlss",
            displayName = "DLSS",
            sources = listOf(
                RuntimeSource.Direct(
                    "https://raw.githubusercontent.com/NVIDIA/DLSS/v310.9.16/lib/Windows_x86_64/rel/nvngx_dlss.dll",
                    RuntimeFile("nvngx_dlss.dll", 58_956_912, "d00b5b0ab29c3ca101b70c3a5ecb3a01b7ef33766a3383a28a18623083e6123e"),
                ),
            ),
            addon = DlssAddon.LIBRARY,
        ),
    )

    private val platform: String? by lazy {
        NativeBridge.platformId(System.getProperty("os.name").orEmpty(), System.getProperty("os.arch").orEmpty())
    }

    val platformSupported: Boolean
        get() = platform == WINDOWS || platform == LINUX

    internal val downloadsSupported: Boolean
        get() = platform == WINDOWS

    val fsrBuiltIn: Boolean by lazy {
        platform == LINUX || (platform == WINDOWS && System.getenv("RESOWOLUTION_FSR_BACKEND") == "builtin")
    }

    val builtInMask: Int
        get() = if (fsrBuiltIn) NativeBridge.providerBit(NativeBridge.PROVIDER_FSR) else 0

    internal fun isBuiltIn(provider: Int): Boolean = provider == NativeBridge.PROVIDER_FSR && fsrBuiltIn

    private val installer: RuntimeInstaller by lazy {
        RuntimeInstaller(TemporalRuntime.runtimesDirectory, SPECS)
    }

    fun state(provider: Int): RuntimeState = installer.state(provider)

    fun lastError(provider: Int): String? = installer.lastError(provider)

    fun request(provider: Int) = installer.request(provider)
}
