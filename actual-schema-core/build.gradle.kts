plugins {
    kotlin("jvm")
    `java-library`
    `maven-publish`
    id("org.jetbrains.dokka-javadoc")
}

dependencies {
    implementation("org.liquibase:liquibase-core:5.0.3")
    implementation("org.postgresql:postgresql:42.7.15")
    implementation("org.testcontainers:testcontainers-postgresql:2.0.5")

    // Publish these shared runtime versions as dependencies so Maven and Gradle both use them.
    runtimeOnly("org.apache.commons:commons-compress:1.28.0")
    runtimeOnly("commons-codec:commons-codec:1.23.0")
    runtimeOnly("org.apache.commons:commons-lang3:3.20.0")
    runtimeOnly("commons-io:commons-io:2.22.0")
    runtimeOnly("org.yaml:snakeyaml:2.6")
    runtimeOnly("com.opencsv:opencsv:5.12.0")
}

publishing {
    publications {
        create<MavenPublication>("core") {
            from(components["java"])
        }
    }
    repositories {
        maven {
            name = "staging"
            url = rootProject.layout.buildDirectory.dir("staging-deploy").get().asFile.toURI()
        }
    }
}
