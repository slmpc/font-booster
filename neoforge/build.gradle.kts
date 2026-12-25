plugins {
    alias(libs.plugins.moddev)
}

dependencies {
    implementation(jarJar(libs.msdfgen.get())!!)
}

neoForge {
    version = libs.versions.neoforge.get()
    runs {
        configureEach {
            systemProperty("terminal.jline", "true")
        }

        register("client") {
            client()
        }
    }
    mods {
        register("fontbooster") {
            sourceSet(sourceSets.main.get())
        }
    }
}
