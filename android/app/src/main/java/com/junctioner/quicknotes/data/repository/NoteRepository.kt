package com.junctioner.quicknotes.data.repository

import com.junctioner.quicknotes.data.database.NoteDao
import com.junctioner.quicknotes.data.database.NoteEntity
import com.junctioner.quicknotes.data.location.LocationSnapshot
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class NoteRepository(
    private val noteDao: NoteDao
) {
    val notes: Flow<List<NoteEntity>> = noteDao.observeAll()

    fun observeNote(id: String): Flow<NoteEntity?> = noteDao.observeById(id)

    suspend fun save(
        content: String,
        createdAt: Long,
        location: LocationSnapshot?
    ): NoteEntity {
        require(content.isNotBlank()) { "记录内容不能为空" }

        val note = NoteEntity(
            id = UUID.randomUUID().toString(),
            content = content,
            title = createTitle(content),
            createdAt = createdAt,
            latitude = location?.latitude,
            longitude = location?.longitude,
            address = location?.address
        )
        noteDao.insert(note)
        return note
    }

    val unpushedCount: Flow<Int> = noteDao.observeUnpushedCount()
    val lastPushedAt: Flow<Long?> = noteDao.observeLastPushedAt()

    suspend fun getUnpushedCommittedNotes(): List<NoteEntity> =
        noteDao.getUnpushedCommittedNotes()

    suspend fun markPushed(ids: List<String>, pushedAt: Long) =
        noteDao.markPushed(ids, pushedAt)

    suspend fun getPendingExports(): List<NoteEntity> = noteDao.getPendingExports()

    suspend fun updateExportState(
        id: String,
        markdownStatus: String,
        gitStatus: String,
        commitHash: String?,
        lastError: String?
    ) = noteDao.updateExportState(
        id, markdownStatus, gitStatus, commitHash, lastError
    )

    private fun createTitle(content: String): String {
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
