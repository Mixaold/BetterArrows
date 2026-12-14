pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/") { name = "Fabric" }
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
        maven("https://maven.kikugie.dev/snapshots") { name = "KikuGie Snapshots" }
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.9.8"
    id("dev.kikugie.loom-back-compat") version "0.4.2"
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

stonecutter {
    create(rootProject) {
        // 1.21.1, 1.21.3, 1.21.4, 1.21.5, 1.21.10, 1.21.11 = obfuscated, remapping Loom.
        // 26.1.2, 26.3, 26.4 = unobfuscated, non-remapping Loom.
        // loom-back-compat picks the variant per node automatically (Stonecutter version >=26 => unobf).
        versions("1.21.1", "1.21.3", "1.21.4", "1.21.5", "1.21.10", "1.21.11", "26.1.2", "26.3", "26.4")
        vcsVersion = "26.1.2"
    }
}

rootProject.name = "betterarrows"
