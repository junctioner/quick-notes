package com.junctioner.quicknotes.data.repository

/**
 * Deterministic title generation shared by persistence and unit tests.
 * The original note content is never modified.
 */
object NoteTitleGenerator {
    fun create(content: String): String {
        val firstLine = content.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
            .orEmpty()

        val cleaned = firstLine
            .replace(Regex("^#{1,6}\\s*"), "")
            .replace(Regex("^[>*+\\-]\\s*"), "")
            .replace("**", "")
            .replace("__", "")
            .replace("*", "")
            .replace("_", "")
            .trim()

        val title = cleaned.ifBlank { firstLine }
        return if (title.length > 30) title.take(30).trimEnd() + "…" else title
    }
}
