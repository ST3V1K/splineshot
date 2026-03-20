plugins {
    java
    id("io.papermc.paperweight.userdev")
    id("com.gradleup.shadow")
    id("xyz.jpenilla.run-paper") version "3.0.+"
}

dependencies {
    implementation(project(":splineshot-api"))

    paperweight.paperDevBundle("${property("paper_version")}")

    // Adventure — shaded for Spigot support; adventure-platform-bukkit bridges to
    // Paper's native Adventure at runtime so Component types don't conflict.
    implementation("net.kyori:adventure-platform-bukkit:4.3.4")

    implementation("org.incendo:cloud-paper:2.0.0-beta.14")
    implementation("org.incendo:cloud-annotations:2.0.0")
    annotationProcessor("org.incendo:cloud-annotations:2.0.0")
    compileOnly("com.github.retrooper:packetevents-spigot:2.11.2")

    compileOnly("org.projectlombok:lombok:1.18.44")
    annotationProcessor("org.projectlombok:lombok:1.18.44")
}

tasks {
    processResources {
        inputs.property("version", project.version)
        filesMatching(listOf("plugin.yml", "paper-plugin.yml")) {
            expand("version" to project.version)
        }
    }
    shadowJar {
        archiveClassifier.set("")
        relocate("me.st3v1k.splineshot.lib", "me.st3v1k.splineshot.plugin.lib")
        relocate("org.incendo.cloud", "me.st3v1k.splineshot.plugin.libs.cloud")
    }
    runServer {
        minecraftVersion("1.21.11")
        downloadPlugins {
            modrinth("packetevents", "2.11.2+spigot")
        }
    }
}

runPaper.folia.registerTask {
    minecraftVersion("1.21.11")
    downloadPlugins {
        modrinth("packetevents", "2.11.2+spigot")
    }
}
