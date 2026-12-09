import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    kotlin("jvm") version "2.3.21" apply false
    kotlin("plugin.sam.with.receiver") version "2.3.21" apply false
    id("com.gradle.plugin-publish") version "2.1.1" apply false
    id("org.jetbrains.dokka-javadoc") version "2.2.0" apply false
}

subprojects {
    group = rootProject.group
    version = rootProject.version

    plugins.withId("org.jetbrains.kotlin.jvm") {
        extensions.configure<KotlinJvmProjectExtension> {
            jvmToolchain(17)
            compilerOptions {
                // Gradle 8.5 compiles consumer build scripts with Kotlin 1.9.
                languageVersion.set(KotlinVersion.KOTLIN_1_9)
                apiVersion.set(KotlinVersion.KOTLIN_1_9)
            }
        }
        extensions.configure<JavaPluginExtension> {
            withSourcesJar()
            withJavadocJar()
        }
        dependencies {
            "implementation"("org.jetbrains.kotlin:kotlin-stdlib:1.9.20")
            "testImplementation"(platform("org.junit:junit-bom:5.14.4"))
            "testImplementation"("org.junit.jupiter:junit-jupiter")
            "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
        }
        tasks.withType<Test>().configureEach {
            useJUnitPlatform()
        }
    }

    plugins.withId("org.jetbrains.dokka-javadoc") {
        tasks.named<Jar>("javadocJar") {
            from(tasks.named("dokkaGeneratePublicationJavadoc"))
        }
    }

    plugins.withId("maven-publish") {
        extensions.configure<PublishingExtension> {
            publications.withType<MavenPublication>().configureEach {
                pom {
                    name.set(project.name)
                    description.set("Generates PostgreSQL schema DDL by applying Liquibase migrations to a temporary database.")
                    url.set("https://github.com/YRashid/actual-schema-gradle-plugin")
                    licenses {
                        license {
                            name.set("The Apache License, Version 2.0")
                            url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                            distribution.set("repo")
                        }
                    }
                    developers {
                        developer {
                            id.set("YRashid")
                            name.set("YRashid")
                            url.set("https://github.com/YRashid")
                        }
                    }
                    scm {
                        connection.set("scm:git:https://github.com/YRashid/actual-schema-gradle-plugin.git")
                        developerConnection.set("scm:git:ssh://git@github.com/YRashid/actual-schema-gradle-plugin.git")
                        url.set("https://github.com/YRashid/actual-schema-gradle-plugin")
                    }
                }
            }
        }
    }
}
