import net.fabricmc.loom.task.RemapJarTask
import org.apache.commons.lang3.SystemUtils
import org.gradle.api.internal.tasks.compile.HasCompileOptions
import org.gradle.kotlin.dsl.provideDelegate

val projectName: String by project
val baseGroup: String by project
val modid: String by project
val modVersion: String by project

val mcVersion: String by project
val mcpVersion: String by project
val forgeVersion: String by project

val kotlinVersion: String by project

plugins {
    idea
    java
    kotlin("jvm")
    id("gg.essential.loom")
    id("dev.architectury.architectury-pack200")
    id("com.github.johnrengelman.shadow") version "8.1.1"
}

group = baseGroup

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(8))
}

loom {
//    launchConfigs {
//        "client" {
//            // If you don't want mixins, remove these lines
//            property("mixin.debug", "true")
//            arg("--tweakClass", "org.spongepowered.asm.launch.MixinTweaker")
//        }
//    }
    runConfigs {
        "client" {
            if (SystemUtils.IS_OS_MAC_OSX) {
                // This argument causes a crash on macOS
                vmArgs.remove("-XstartOnFirstThread")
            }

//            property("fml.coreMods.load", "club.sk1er.patcher.tweaker.PatcherTweaker")
        }
        remove(getByName("server"))
    }
    forge {
        pack200Provider.set(dev.architectury.pack200.java.Pack200Adapter())
//        // If you don't want mixins, remove this lines
//        mixinConfig("mixins.$modid.json")
//        if (transformerFile.exists()) {
//            println("Installing access transformer")
//            accessTransformer(transformerFile)
//        }
    }
//    // If you don't want mixins, remove these lines
//    mixin {
//        defaultRefmapName.set("mixins.$modid.refmap.json")
//    }
}


    val shadowImpl: Configuration by configurations.creating {
        configurations.implementation.get().extendsFrom(this)
    }

tasks {
    // If weird stuff is happening, change it to modify `inputs` again
    processResources { filesMatching(listOf("mcmod.info", "mixins.$modid.json")) {
        expand(
            "projectName" to projectName,
            "modVersion" to modVersion,
            "mcVersion" to mcVersion,
            "modid" to modid,
        )
    } }

//    rename("accesstransformer.cfg", "META-INF/${modid}_at.cfg")

    withType(AbstractCompile::class) {
        if (this is HasCompileOptions)
            options.encoding = "UTF-8"
    }

    // Custom jar management

    withType(org.gradle.jvm.tasks.Jar::class) {
        archiveBaseName.set(modid)
        manifest.attributes.run {
            this["FMLCorePluginContainsFMLMod"] = "true"
            this["ForceLoadAsMod"] = "true"

            // If you don't want mixins, remove these lines
//            this["TweakClass"] = "org.spongepowered.asm.launch.MixinTweaker"
//            this["MixinConfigs"] = "mixins.$modid.json"
//    	    if (transformerFile.exists())
//    			this["FMLAT"] = "${modid}_at.cfg"
        }
    }

    val remapJar by named<RemapJarTask>("remapJar") {
        archiveClassifier.set("")
        from(shadowJar)
        input.set(shadowJar.get().archiveFile)
    }

    jar {
        archiveClassifier.set("without-deps")
        destinationDirectory.set(layout.buildDirectory.dir("intermediates"))
    }

    shadowJar {
        destinationDirectory.set(layout.buildDirectory.dir("intermediates"))
        archiveClassifier.set("non-obfuscated-with-deps")
        configurations = listOf(shadowImpl)
        doLast {
            configurations.forEach {
                println("Copying dependencies into mod: ${it.files}")
            }
        }

        // If you want to include other dependencies and shadow them, you can relocate them in here
//        fun relocate(name: String) = relocate(name, "$baseGroup.deps.$name")
    }

    assemble.get().dependsOn(remapJar)
}

// copy-paste
sourceSets.main {
    output.setResourcesDir(sourceSets.main.flatMap { it.java.classesDirectory })
}

repositories {
    mavenCentral()
    maven("https://repo.spongepowered.org/maven/")
    maven("https://oss.sonatype.org/content/repositories/snapshots")
//    maven("https://pkgs.dev.azure.com/djtheredstoner/DevAuth/_packaging/public/maven/v1")
}

dependencies {
    minecraft("com.mojang:minecraft:$mcVersion")
    mappings("de.oceanlabs.mcp:mcp_stable:$mcpVersion-$mcVersion")
    forge("net.minecraftforge:forge:$mcVersion-$forgeVersion")
    shadowImpl("org.jetbrains.kotlin:kotlin-stdlib-jdk8:$kotlinVersion")
    shadowImpl("org.jetbrains.kotlin:kotlin-script-util:1.8.22")
    shadowImpl("org.jetbrains.kotlin:kotlin-compiler-embeddable:$kotlinVersion")
//    shadowImpl("org.jetbrains.kotlin:kotlin-scripting-compiler-embeddable:$kotlinVersion")
//    runtimeOnly("me.djtheredstoner:DevAuth-forge-legacy:1.2.1")
}
