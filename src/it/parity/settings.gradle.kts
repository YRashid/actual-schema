pluginManagement {
    repositories {
        mavenLocal()
        mavenCentral()
    }
    plugins {
        id("io.github.yrashid.actual-schema") version providers.gradleProperty("pluginVersion").get()
    }
}

rootProject.name = "schema-parity"
