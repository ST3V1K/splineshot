plugins {
    java
    id("io.papermc.paperweight.userdev")
    id("com.gradleup.shadow")
    id("xyz.jpenilla.run-paper") version "3.0.+"
}

dependencies {
    implementation(project(":splineshot-api"))

    paperweight.paperDevBundle("${property("paper_version")}")
    implementation("net.kyori:adventure-text-minimessage:4.26.1")

    implementation("org.incendo:cloud-paper:2.0.0-beta.14")
    implementation("org.incendo:cloud-annotations:2.0.0")
    annotationProcessor("org.incendo:cloud-annotations:2.0.0")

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
        relocate("org.incendo.cloud", "me.st3v1k.splineshot.plugin.cloud")
    }
    runServer {
        minecraftVersion("1.21.11")
    }
}

runPaper.folia.registerTask()
