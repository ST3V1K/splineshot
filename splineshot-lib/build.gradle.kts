plugins {
    java
    `java-library`
    `maven-publish`
    id("io.papermc.paperweight.userdev")
}

dependencies {
    paperweight.paperDevBundle("${property("paper_version")}")

    compileOnly("org.projectlombok:lombok:1.18.44")
    annotationProcessor("org.projectlombok:lombok:1.18.44")
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            artifactId = "splineshot-lib"
            from(components["java"])
        }
    }
}
