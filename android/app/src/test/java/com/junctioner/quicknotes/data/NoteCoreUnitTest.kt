package com.junctioner.quicknotes.data

import com.junctioner.quicknotes.data.database.NoteEntity
import com.junctioner.quicknotes.data.markdown.NoteMarkdownWriter
import com.junctioner.quicknotes.data.repository.NoteTitleGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteTitleGeneratorTest {
    @Test
    fun usesFirstNonBlankLineAndRemovesMarkdownHeading() {
        assertEquals("今天的计划", NoteTitleGenerator.create("\n  ## 今天的计划  \n第二行"))
    }

    @Test
    fun removesListPrefixAndEmphasis() {
        assertEquals("重要事项", NoteTitleGenerator.create("- **重要事项**"))
    }

    @Test
    fun truncatesLongTitleToThirtyCharactersPlusEllipsis() {
        val title = NoteTitleGenerator.create("一二三四五六七八九十一二三四五六七八九十一二三四五六七八九十一二三四五六七八九十")
        assertEquals(31, title.length)
        assertTrue(title.endsWith("…"))
    }

    @Test
    fun fallsBackToOriginalFirstLineWhenMarkdownCleanupIsEmpty() {
        assertEquals("***", NoteTitleGenerator.create("***"))
    }

    @Test
    fun blankContentProducesBlankTitle() {
        assertEquals("", NoteTitleGenerator.create(" \n \t"))
    }
}

class NoteMarkdownWriterTest {
    @Test
    fun buildsUtcMonthPathAndPreservesOriginalBody() {
        val note = note(createdAt = 1_767_225_600_000L, content = "# 原始标题\n\n正文")
        assertTrue(NoteMarkdownWriter.relativePath(note).startsWith("notes/2026/01/"))
        val markdown = NoteMarkdownWriter.render(note)
        assertTrue(markdown.endsWith("# 原始标题\n\n正文\n"))
    }

    @Test
    fun quotesYamlStringsContainingSpecialCharacters() {
        val note = note(address = "A \"quoted\" path\\line\nnext")
        val markdown = NoteMarkdownWriter.render(note)
        assertTrue(markdown.contains("address: \"A \\\"quoted\\\" path\\\\line\\nnext\""))
    }

    @Test
    fun writesNullForMissingLocation() {
        val markdown = NoteMarkdownWriter.render(note())
        assertTrue(markdown.contains("latitude: null"))
        assertTrue(markdown.contains("longitude: null"))
        assertTrue(markdown.contains("address: null"))
    }

    private fun note(
        createdAt: Long = 1_767_225_600_000L,
        content: String = "测试内容",
        address: String? = null
    ) = NoteEntity(
        id = "00000000-0000-0000-0000-000000000001",
        content = content,
        title = "测试",
        createdAt = createdAt,
        address = address
    )
}
