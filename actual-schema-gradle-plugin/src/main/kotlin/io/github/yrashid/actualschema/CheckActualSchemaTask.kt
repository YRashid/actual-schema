package io.github.yrashid.actualschema

import io.github.yrashid.actualschema.core.ActualSchema
import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

@DisableCachingByDefault(because = "This verification task has no outputs")
abstract class CheckActualSchemaTask : DefaultTask() {
    // InputFiles deliberately permits a missing snapshot so the task can report an actionable
    // generateActualSchema command instead of Gradle failing during input validation.
    @get:InputFiles
    @get:Optional
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val expectedSchemaFile: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val generatedSchemaFile: RegularFileProperty

    @TaskAction
    fun checkSchema() {
        val expected = expectedSchemaFile.get().asFile
        val generated = generatedSchemaFile.get().asFile
        ActualSchema.check(expected, generated, "./gradlew generateActualSchema")
        logger.lifecycle("Actual database schema is up to date: {}", expected)
    }
}
