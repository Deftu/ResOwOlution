plugins {
    id("dev.kikugie.stonecutter")
    id("org.polyfrost.mod.root")
}

stonecutter active "26.3-fabric" /* [SC] DO NOT EDIT */

polyfrost {
    replacements {
        classTweakerNamed()
    }
    format { ratchetFrom = "origin/main" }
}

stonecutter parameters {
    replacements {
        string(eval(current.version, "<1.21.11")) {
            replace("net.minecraft.Util", "net.minecraft.util.Util")
        }
    }
}

val nativeDir = file("native")
val nativeBuildDir = nativeDir.resolve("build/release")

tasks.register<Exec>("buildNative") {
    group = "build"
    description = "Builds the native temporal upscaler bridge"
    onlyIf { System.getProperty("os.name").startsWith("Windows") }
    inputs.files(fileTree(nativeDir) { include("CMakeLists.txt", "cmake/**", "include/**", "src/**", "shaders/**", "tools/**", "patches/**") })
    outputs.dir(nativeBuildDir.resolve("natives"))
    workingDir = nativeDir
    commandLine(
        "cmd", "/c",
        "cmake -S . -B build/release -G \"Visual Studio 17 2022\" -A x64 -DRESOWOLUTION_STAGE_SDK_RUNTIMES=OFF && cmake --build build/release --config Release --target resowolution_native"
    )
}
