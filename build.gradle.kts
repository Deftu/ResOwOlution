plugins {
    id("org.polyfrost.mod")
    kotlin("jvm")
    kotlin("plugin.compose")
}

polyfrost {
    oneconfig("config", "config-impl", "events", "hud", "internal", "notifications", "ui", "utils")
    fabricApi = false
    lint {
        // MineBench metric IDs
        ignoreLangKeys("resowolution.render_width", "resowolution.render_height", "resowolution.upscaler_gpu_ms")
    }
    modJson {
        property("polycompose_version", prop("deps.polycompose"))
        onlyOn("ornithe") {
            entrypoint("polydium-vulkan", "dev.deftu.resowolution.temporal.polydium.PolydiumLegacyHooks", adapter = "kotlin")
        }
        optionalMixins(
            "resowolution.iris.mixins.json",
            "resowolution.cera.mixins.json",
            "resowolution.argentum.mixins.json",
            "resowolution.polydium.mixins.json",
            "resowolution.vulkanmod.mixins.json",
        )
    }
}

// PolyCompose ships its own patched Compose UI and Skiko, and refuses to start next to the stock ones.
configurations.runtimeClasspath {
    exclude(group = "org.jetbrains.skiko")
    for (module in arrayOf("ui", "ui-desktop", "ui-skiko", "ui-skiko-desktop")) {
        exclude(group = "org.jetbrains.compose.ui", module = module)
    }
}

dependencies {
    fun prop(key: String) = polyfrost.propOrNull("deps.$key")

    modImplementation("org.polyfrost:polycompose-${sc.current.version}-${sc.current.project.substringAfterLast('-')}:${prop("polycompose")}")
    prop("argentum")?.let { modCompileOnly("dev.rdh:argentum:$it") { isTransitive = false } }
    prop("cera")?.let { cera ->
        modCompileOnly("maven.modrinth:cera:$cera") { isTransitive = false }
        // Cera nests swansong as jar-in-jar, which Loom leaves off the compile classpath.
        val ceraJar = configurations.detachedConfiguration(dependencies.create("maven.modrinth:cera:$cera")).apply { isTransitive = false }
        val ceraNestedJars = tasks.register<Sync>("extractCeraNestedJars") {
            from(zipTree(provider { ceraJar.singleFile })) {
                include("META-INF/jars/*.jar")
                eachFile { path = name }
            }
            includeEmptyDirs = false
            into(layout.buildDirectory.dir("cera-nested-jars"))
        }
        compileOnly(fileTree(ceraNestedJars.map { it.destinationDir }).builtBy(ceraNestedJars))
    }
    prop("iris")?.let { modCompileOnly("maven.modrinth:iris:$it") { isTransitive = false } }
    prop("polydium")?.let { modCompileOnly("org.polyfrost:polydium:$it") { isTransitive = false } }
    prop("vulkanmod")?.let { modCompileOnly("maven.modrinth:vulkanmod:$it") { isTransitive = false } }
    prop("polydium_legacy")?.let { compileOnly("org.polyfrost:polydium:$it") { isTransitive = false } }
    prop("lwjgl_vulkan")?.let { compileOnly("org.lwjgl:lwjgl-vulkan:$it") }
    compileOnly("dev.deftu:minebench-api:${prop("minebench_api")}")
}

val legacyShaders = tasks.register("generateLegacyShaders") {
    val shaderSources = rootProject.file("src/main/resources/assets/resowolution/shaders/core")
    val outputRoot = layout.buildDirectory.dir("generated/legacyShaders")
    inputs.files(fileTree(shaderSources) { include("*.fsh") })
    outputs.dir(outputRoot)
    doLast {
        val extension = "#extension GL_ARB_separate_shader_objects : require"
        val extensionBetweenBlanks = Regex("(\\r?\\n\\r?\\n)" + Regex.escape(extension) + "\\r?\\n\\r?\\n")
        val extensionLine = Regex("(?m)^" + Regex.escape(extension) + "\\r?\\n")
        val locationQualifier = Regex("(?m)^layout\\(location = \\d\\) (in|out) ")
        val outputDir = outputRoot.get().asFile.resolve("assets/resowolution/shaders/core")
        outputDir.deleteRecursively()
        outputDir.mkdirs()
        shaderSources.listFiles { file -> file.extension == "fsh" }!!.forEach { file ->
            val legacy = file.readText()
                .replaceFirst("#version 330", "#version 150")
                .replace(extensionBetweenBlanks, "$1")
                .replace(extensionLine, "")
                .replace(locationQualifier, "$1 ")
            outputDir.resolve("${file.nameWithoutExtension}_legacy.fsh").writeText(legacy)
        }
    }
}

tasks.processResources {
    from(legacyShaders)
    dependsOn(rootProject.tasks.named("buildNative"))
    from(rootProject.file("native/build/release/natives")) {
        into("natives")
    }
}
