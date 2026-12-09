import org.gradle.plugin.compatibility.compatibility

plugins {
    kotlin("jvm")
    kotlin("plugin.sam.with.receiver")
    `java-gradle-plugin`
    id("com.gradle.plugin-publish")
    id("org.jetbrains.dokka-javadoc")
}

samWithReceiver {
    annotation("org.gradle.api.HasImplicitReceiver")
}

dependencies {
    implementation(project(":actual-schema-core"))
    testImplementation(gradleTestKit())
}

gradlePlugin {
    website.set("https://github.com/YRashid/actual-schema-gradle-plugin")
    vcsUrl.set("https://github.com/YRashid/actual-schema-gradle-plugin")

    plugins {
        create("actualSchema") {
            id = "io.github.yrashid.actual-schema"
            implementationClass = "io.github.yrashid.actualschema.ActualSchemaPlugin"
            displayName = "Actual Schema Gradle Plugin"
            description =
                "Generates actual PostgreSQL schema DDL by applying Liquibase migrations to a temporary database."
            tags.set(listOf("postgresql", "liquibase", "schema", "database", "migration", "testcontainers"))
            compatibility {
                features {
                    configurationCache.set(true)
                }
            }
        }
    }
}

val functionalTestSourceSet = sourceSets.create("functionalTest")

configurations[functionalTestSourceSet.implementationConfigurationName]
    .extendsFrom(configurations.testImplementation.get())
configurations[functionalTestSourceSet.runtimeOnlyConfigurationName]
    .extendsFrom(configurations.testRuntimeOnly.get())

gradlePlugin.testSourceSets(functionalTestSourceSet)

val functionalTest = tasks.register<Test>("functionalTest") {
    description = "Runs Gradle TestKit functional tests (Docker is required)."
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    testClassesDirs = functionalTestSourceSet.output.classesDirs
    classpath = functionalTestSourceSet.runtimeClasspath
    useJUnitPlatform()
    shouldRunAfter(tasks.test)
}

dependencies {
    "functionalTestImplementation"("org.testcontainers:testcontainers:2.0.5")
}

tasks.check {
    dependsOn(functionalTest)
}
