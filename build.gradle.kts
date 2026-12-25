plugins {
    base
}

val mcVersion = libs.versions.minecraft.get()
val javaVersion = libs.versions.java.get()
val metadata = mapOf(
    "version" to version.toString(),
    "minecraft" to mcVersion,
    "java" to javaVersion,
    "fabricLoader" to libs.versions.fabric.loader.get(),
    "neoForge" to libs.versions.neoforge.get(),
    "fml" to libs.versions.fml.get()
)

subprojects {
    apply(plugin = "java")
    group = "com.github.fontbooster"
    version = rootProject.version

    repositories {
        exclusiveContent {
            forRepository { maven("https://jitpack.io") }
            filter { includeModule("com.github.slmpc", "msdfgen-java") }
        }
        mavenCentral()
    }

    // Each loader compiles the shared sources against its own Minecraft classpath.
    extensions.configure<JavaPluginExtension> {
        toolchain.languageVersion.set(JavaLanguageVersion.of(javaVersion))
        sourceSets.named("main") {
            java.srcDir(rootProject.file("common/src/main/java"))
            resources.srcDir(rootProject.file("common/src/main/resources"))
        }
    }
    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
    }
    tasks.named<ProcessResources>("processResources") {
        inputs.properties(metadata)
        filesMatching(listOf("fabric.mod.json", "META-INF/neoforge.mods.toml")) {
            expand(metadata)
        }
    }
    tasks.named<Jar>("jar") {
        archiveBaseName.set("FontBooster-${project.name}-$mcVersion")
        from(rootProject.file("LICENSE"))
    }
}

tasks.register<Sync>("buildRelease") {
    group = "build"
    description = "Build both client mods and collect the installable jars."
    dependsOn(subprojects.map { it.tasks.named("build") })
    from(subprojects.map { it.tasks.named<Jar>("jar").flatMap { jar -> jar.archiveFile } })
    into(layout.buildDirectory.dir("libs"))
}
