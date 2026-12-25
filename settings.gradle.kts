pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net") {
            content { includeGroupAndSubgroups("net.fabricmc") }
        }
        gradlePluginPortal()
        mavenCentral()
    }
}

rootProject.name = "FontBooster"
include("fabric", "neoforge")
