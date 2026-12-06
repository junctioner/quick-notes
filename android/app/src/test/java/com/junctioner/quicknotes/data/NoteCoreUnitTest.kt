package com.junctioner.quicknotes.data

import com.junctioner.quicknotes.data.database.NoteEntity
import com.junctioner.quicknotes.data.database.NoteFragmentEntity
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

    @Test
    fun rendersGroupFragmentsInOrderWithTheirOwnMetadata() {
        val first = NoteFragmentEntity(
            id = "fragment-1",
            groupId = "group-1",
            draftKey = "active-draft",
            content = "第一块内容",
            createdAt = 1_767_225_600_000L,
            updatedAt = 1_767_225_700_000L,
            createdAddress = "创建地点",
            updatedAddress = "修改地点",
            sortOrder = 0
        )
        val second = NoteFragmentEntity(
            id = "fragment-2",
            groupId = "group-1",
            draftKey = "active-draft",
            content = "第二块内容",
            createdAt = 1_767_225_800_000L,
            updatedAt = 1_767_225_900_000L,
            sortOrder = 1
        )

        val markdown = NoteMarkdownWriter.render(
            note(content = "合并正文"),
            listOf(first, second)
        )

        assertTrue(markdown.indexOf("第一块内容") < markdown.indexOf("第二块内容"))
        assertTrue(markdown.contains("created_location: \"创建地点\""))
        assertTrue(markdown.contains("updated_location: \"修改地点\""))
        assertTrue(markdown.contains("created_location: \"未记录\""))
        assertTrue(!markdown.contains("合并正文"))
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
