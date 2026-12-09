package io.github.yrashid.actualschema

import io.github.yrashid.actualschema.core.ActualSchema
import io.github.yrashid.actualschema.core.PostgreSqlGenerationConfig
import io.github.yrashid.actualschema.core.SchemaLogger
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.logging.Logging
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty
import org.gradle.workers.WorkAction
import org.gradle.workers.WorkParameters

interface GenerateSchemaWorkParameters : WorkParameters {
    val changelogFile: RegularFileProperty
    val resourceBaseDir: DirectoryProperty
    val outputFile: RegularFileProperty
    val postgresImage: Property<String>
    val postgresImageCompatibleSubstituteFor: Property<String>
    val postgresStartupTimeoutSeconds: Property<Int>
    val databaseName: Property<String>
    val username: Property<String>
    val password: Property<String>
    val schemas: ListProperty<String>
    val excludedTables: SetProperty<String>
    val liquibaseContexts: ListProperty<String>
    val liquibaseLabels: ListProperty<String>
    val liquibaseParameters: MapProperty<String, String>
    val liquibaseDefaultSchema: Property<String>
    val liquibaseSchema: Property<String>
    val liquibaseChangeLogTable: Property<String>
    val liquibaseChangeLogLockTable: Property<String>
    val includeLiquibaseTables: Property<Boolean>
    val normalizeOutput: Property<Boolean>
}

abstract class GenerateSchemaWorkAction : WorkAction<GenerateSchemaWorkParameters> {
    override fun execute() {
        val config = PostgreSqlGenerationConfig(
            changelog = parameters.changelogFile.get().asFile,
            resourceBaseDir = parameters.resourceBaseDir.get().asFile,
            image = parameters.postgresImage.get(),
            imageCompatibleSubstituteFor = parameters.postgresImageCompatibleSubstituteFor.get(),
            startupTimeoutSeconds = parameters.postgresStartupTimeoutSeconds.get(),
            databaseName = parameters.databaseName.get(),
            username = parameters.username.get(),
            password = parameters.password.get(),
            schemas = parameters.schemas.get(),
            excludedTables = parameters.excludedTables.get(),
            liquibaseContexts = parameters.liquibaseContexts.get(),
            liquibaseLabels = parameters.liquibaseLabels.get(),
            liquibaseParameters = parameters.liquibaseParameters.get(),
            liquibaseDefaultSchema = parameters.liquibaseDefaultSchema.orNull,
            liquibaseSchema = parameters.liquibaseSchema.orNull,
            liquibaseChangeLogTable = parameters.liquibaseChangeLogTable.get(),
            liquibaseChangeLogLockTable = parameters.liquibaseChangeLogLockTable.get(),
            includeLiquibaseTables = parameters.includeLiquibaseTables.get(),
            normalizeOutput = parameters.normalizeOutput.get()
        )
        ActualSchema.generate(config, parameters.outputFile.get().asFile, LOGGER)
    }

    private companion object {
        val LOGGER = object : SchemaLogger {
            private val log = Logging.getLogger(GenerateSchemaWorkAction::class.java)

            override fun info(message: String) {
                log.lifecycle(message)
            }

            override fun warn(message: String, cause: Throwable) {
                log.warn(message, cause)
            }
        }
    }
}
