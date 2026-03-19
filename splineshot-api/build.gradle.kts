plugins {
    java
    `java-library`
    `maven-publish`
}

dependencies {
    api(project(":splineshot-lib"))

    compileOnly("io.papermc.paper:paper-api:${property("paper_version")}")
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            artifactId = "splineshot-api"
            from(components["java"])
        }
    }
}
