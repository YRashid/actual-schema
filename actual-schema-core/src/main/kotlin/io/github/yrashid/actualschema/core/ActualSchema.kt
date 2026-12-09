package io.github.yrashid.actualschema.core

import java.io.File
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

interface SchemaLogger {
    fun info(message: String)
    fun warn(message: String, cause: Throwable)
}

open class SchemaException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

class SnapshotMismatchException(message: String) : SchemaException(message)

object ActualSchema {
    @JvmStatic
    fun generate(config: PostgreSqlGenerationConfig, destination: File, logger: SchemaLogger) {
        config.validate()
        val target = destination.absoluteFile.toPath()
        val directory = target.parent ?: throw SchemaException("Output file must have a parent directory: $target")
        try {
            Files.createDirectories(directory)
            val temporary = Files.createTempFile(directory, target.fileName.toString(), ".tmp")
            try {
                val dump = PostgreSqlSchemaGenerator(logger).generate(config)
                Files.writeString(temporary, dump)
                try {
                    Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                } catch (_: AtomicMoveNotSupportedException) {
                    Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING)
                }
            } finally {
                Files.deleteIfExists(temporary)
            }
        } catch (exception: IOException) {
            throw SchemaException("Cannot write generated schema to $target", exception)
        }
        logger.info("Actual PostgreSQL schema written to $target")
    }

    /** Selects the path to write before checking a snapshot, even when the configured paths coincide. */
    @JvmStatic
    fun checkCandidate(expected: File, defaultCandidate: File): File {
        if (!sameFile(expected, defaultCandidate)) {
            return defaultCandidate
        }
        val alternate = File(defaultCandidate.parentFile, "candidate-" + defaultCandidate.name)
        if (sameFile(expected, alternate)) {
            throw SchemaException("The check candidate and the expected snapshot must be different files: $expected")
        }
        return alternate
    }

    private fun sameFile(first: File, second: File): Boolean =
        try {
            first.canonicalFile == second.canonicalFile ||
                (first.exists() && second.exists() && Files.isSameFile(first.toPath(), second.toPath()))
        } catch (exception: IOException) {
            throw SchemaException("Cannot resolve snapshot paths: $first and $second", exception)
        }

    @JvmStatic
    fun check(expected: File, candidate: File, generateCommand: String) {
        if (!expected.isFile) {
            throw SnapshotMismatchException(
                "Expected schema snapshot does not exist: ${expected.absolutePath}. Run $generateCommand to create it."
            )
        }
        val expectedPath = expected.toPath()
        val candidatePath = candidate.toPath()
        try {
            if (Files.mismatch(expectedPath, candidatePath) != -1L) {
                val diffCommand = "diff -u ${shellQuote(expected.absolutePath)} ${shellQuote(candidate.absolutePath)}"
                throw SnapshotMismatchException(
                    "Actual database schema is out of date: ${expected.absolutePath}. " +
                        "Generated candidate: ${candidate.absolutePath}. " +
                        firstDifferenceDescription(expectedPath, candidatePath) + " " +
                        "Inspect the diff with: $diffCommand. " +
                        "Run $generateCommand and commit the updated schema snapshot."
                )
            }
        } catch (exception: IOException) {
            throw SchemaException("Cannot compare the expected snapshot $expected with $candidate", exception)
        }
    }
}
