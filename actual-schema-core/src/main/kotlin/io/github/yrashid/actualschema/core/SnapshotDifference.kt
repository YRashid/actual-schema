package io.github.yrashid.actualschema.core

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

internal fun firstDifferenceDescription(expected: Path, generated: Path, maxPreviewChars: Int = 160): String {
    val expectedLines = try {
        Files.readAllLines(expected, StandardCharsets.UTF_8)
    } catch (_: Exception) {
        return "The first byte difference is at offset ${Files.mismatch(expected, generated)}."
    }
    val generatedLines = try {
        Files.readAllLines(generated, StandardCharsets.UTF_8)
    } catch (_: Exception) {
        return "The first byte difference is at offset ${Files.mismatch(expected, generated)}."
    }

    val lineCount = maxOf(expectedLines.size, generatedLines.size)
    for (index in 0 until lineCount) {
        val expectedLine = expectedLines.getOrNull(index)
        val generatedLine = generatedLines.getOrNull(index)
        if (expectedLine != generatedLine) {
            return buildString {
                append("First differing line: ")
                append(index + 1)
                append(". Expected: ")
                append(previewLine(expectedLine, maxPreviewChars))
                append(". Generated: ")
                append(previewLine(generatedLine, maxPreviewChars))
                append(".")
            }
        }
    }

    return "The files differ in bytes outside the UTF-8 line comparison."
}

internal fun shellQuote(value: String): String = "'" + value.replace("'", "'\"'\"'") + "'"

private fun previewLine(value: String?, maxPreviewChars: Int): String {
    val preview = value ?: "<missing line>"
    return if (preview.length <= maxPreviewChars) {
        preview
    } else {
        preview.take(maxPreviewChars) + "..."
    }
}
