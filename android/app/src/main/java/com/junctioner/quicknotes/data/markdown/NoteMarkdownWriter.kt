package com.junctioner.quicknotes.data.markdown

import com.junctioner.quicknotes.data.database.NoteEntity
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Renders one note as a portable Markdown document with YAML front matter.
 * JSON string quoting is also valid YAML double-quoted scalar syntax.
 */
object NoteMarkdownWriter {
    private val fileMonthFormatter = DateTimeFormatter.ofPattern("yyyy/MM")
        .withZone(ZoneOffset.UTC)

    fun relativePath(note: NoteEntity): String {
        val month = fileMonthFormatter.format(Instant.ofEpochMilli(note.createdAt))
        return "notes/$month/${note.id}.md"
    }

    fun render(note: NoteEntity): String = buildString {
        appendLine("---")
        appendLine("id: ${yamlString(note.id)}")
        appendLine("created_at: ${yamlString(Instant.ofEpochMilli(note.createdAt).toString())}")
        appendLine("latitude: ${note.latitude?.toString() ?: "null"}")
        appendLine("longitude: ${note.longitude?.toString() ?: "null"}")
        appendLine("address: ${note.address?.let(::yamlString) ?: "null"}")
        appendLine("---")
        appendLine()
        append(note.content)
        if (!note.content.endsWith("\n")) appendLine()
    }

    private fun yamlString(value: String): String = buildString {
        append('"')
        value.forEach { char ->
            when (char) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (char.code < 0x20) {
                    append("\\u%04x".format(char.code))
                } else {
                    append(char)
                }
            }
        }
        append('"')
    }
}
