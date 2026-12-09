package io.github.yrashid.actualschema.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class SnapshotTest {
    @TempDir
    lateinit var tempDir: Path

    @Test
    fun `first difference description reports the changed line`() {
        val expected = tempDir.resolve("expected.sql")
        val generated = tempDir.resolve("generated.sql")
        Files.writeString(
            expected,
            """
            CREATE TABLE public.widget (
                id bigint
            );
            """.trimIndent()
        )
        Files.writeString(
            generated,
            """
            CREATE TABLE public.widget (
                id integer
            );
            """.trimIndent()
        )

        val description = firstDifferenceDescription(expected, generated)

        assertTrue(description.contains("First differing line: 2"))
        assertTrue(description.contains("id bigint"))
        assertTrue(description.contains("id integer"))
    }

    @Test
    fun `shell quote handles paths with spaces and apostrophes`() {
        assertEquals("'/tmp/schema dir/owner'\"'\"'s schema.sql'", shellQuote("/tmp/schema dir/owner's schema.sql"))
    }

    @Test
    fun `check preserves an expected snapshot at the default candidate path`() {
        val expected = tempDir.resolve("schema.sql").toFile()
        expected.writeText("original")
        val candidate = ActualSchema.checkCandidate(expected, tempDir.resolve("./schema.sql").toFile())
        candidate.writeText("changed")

        val failure = assertThrows(SnapshotMismatchException::class.java) {
            ActualSchema.check(expected, candidate, "mvn actual-schema:generate")
        }

        assertEquals("original", expected.readText())
        assertTrue(failure.message.orEmpty().contains("mvn actual-schema:generate"))
        candidate.writeText(expected.readText())
        ActualSchema.check(expected, candidate, "mvn actual-schema:generate")
    }
}
