pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://oss.sonatype.org/content/repositories/snapshots")
        maven("https://maven.architectury.dev/")
        maven("https://maven.fabricmc.net")
        maven("https://maven.minecraftforge.net/")
        maven("https://repo.spongepowered.org/maven/")
        maven("https://repo.essential.gg/repository/maven-releases/")
    }

    val kotlinVersion: String by settings
    val loomVersion: String by settings

    resolutionStrategy {
        eachPlugin {
            when (requested.id.id) {
                "gg.essential.loom" -> useModule("gg.essential:architectury-loom:${loomVersion}")
            }
        }
    }

    plugins {
        kotlin("jvm") version kotlinVersion
        id("gg.essential.loom")// version loomVersion
        id("dev.architectury.architectury-pack200") version "0.1.3"
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version("0.6.0")
}

val projectName: String by settings

rootProject.name = projectName
