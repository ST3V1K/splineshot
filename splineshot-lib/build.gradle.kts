plugins {
    java
    `java-library`
    `maven-publish`
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:${property("paper_version")}")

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