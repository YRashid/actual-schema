package io.github.yrashid.actualschema.core

import java.io.File

class PostgreSqlGenerationConfig(
    val changelog: File,
    val resourceBaseDir: File,
    val image: String,
    val imageCompatibleSubstituteFor: String,
    val startupTimeoutSeconds: Int,
    val databaseName: String,
    val username: String,
    val password: String,
    val schemas: List<String>,
    val excludedTables: Set<String>,
    val liquibaseContexts: List<String>,
    val liquibaseLabels: List<String>,
    val liquibaseParameters: Map<String, String>,
    val liquibaseDefaultSchema: String?,
    val liquibaseSchema: String?,
    val liquibaseChangeLogTable: String,
    val liquibaseChangeLogLockTable: String,
    val includeLiquibaseTables: Boolean,
    val normalizeOutput: Boolean
)

internal fun PostgreSqlGenerationConfig.validate() {
    requireNonBlank(image, "postgresImage")
    requireNonBlank(imageCompatibleSubstituteFor, "postgresImageCompatibleSubstituteFor")
    if (startupTimeoutSeconds <= 0) {
        throw SchemaException("actualSchema.postgresStartupTimeoutSeconds must be greater than zero.")
    }
    requireNonBlank(databaseName, "databaseName")
    requireNonBlank(username, "username")
    requireNonBlank(password, "password")
    schemas.forEach { requireNonBlank(it, "schemas") }
    excludedTables.forEach { requireNonBlank(it, "excludeTables") }
    liquibaseContexts.forEach { requireNonBlank(it, "liquibaseContexts") }
    liquibaseLabels.forEach { requireNonBlank(it, "liquibaseLabels") }
    liquibaseParameters.keys.forEach { requireNonBlank(it, "liquibaseParameters key") }
    liquibaseDefaultSchema?.let { requireNonBlank(it, "liquibaseDefaultSchema") }
    liquibaseSchema?.let { requireNonBlank(it, "liquibaseSchema") }
    requireNonBlank(liquibaseChangeLogTable, "liquibaseChangeLogTable")
    requireNonBlank(liquibaseChangeLogLockTable, "liquibaseChangeLogLockTable")
    if (!changelog.isFile) {
        throw SchemaException("Liquibase changelog not found: ${changelog.absolutePath}")
    }
    if (!changelog.canRead()) {
        throw SchemaException("Liquibase changelog is not readable: ${changelog.absolutePath}")
    }
    if (!resourceBaseDir.isDirectory) {
        throw SchemaException("Liquibase resource base directory not found: ${resourceBaseDir.absolutePath}")
    }
}

private fun requireNonBlank(value: String, propertyName: String) {
    if (value.isBlank()) {
        throw SchemaException("actualSchema.$propertyName must not be blank.")
    }
}

internal fun PostgreSqlGenerationConfig.effectiveExcludedTables(): Set<String> = buildSet {
    addAll(excludedTables)
    if (!includeLiquibaseTables) {
        val metadataSchema = if (schemas.isEmpty()) "*" else liquibaseSchema ?: liquibaseDefaultSchema ?: "public"
        add("$metadataSchema.$liquibaseChangeLogTable")
        add("$metadataSchema.$liquibaseChangeLogLockTable")
    }
}
