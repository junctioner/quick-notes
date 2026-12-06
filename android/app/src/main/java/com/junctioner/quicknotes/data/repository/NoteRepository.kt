package com.junctioner.quicknotes.data.repository

import androidx.room.withTransaction
import com.junctioner.quicknotes.data.database.QuickNotesDatabase
import com.junctioner.quicknotes.data.database.NoteEntity
import com.junctioner.quicknotes.data.database.NoteFragmentEntity
import com.junctioner.quicknotes.data.location.LocationSnapshot
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class NoteRepository(
    private val database: QuickNotesDatabase
) {
    private val noteDao = database.noteDao()

    val notes: Flow<List<NoteEntity>> = noteDao.observeAll()

    fun observeNote(id: String): Flow<NoteEntity?> = noteDao.observeById(id)

    fun observeDraftFragments(draftKey: String): Flow<List<NoteFragmentEntity>> =
        noteDao.observeDraftFragments(draftKey)

    fun observeFragmentsByGroup(groupId: String): Flow<List<NoteFragmentEntity>> =
        noteDao.observeFragmentsByGroup(groupId)

    suspend fun addFragment(
        draftKey: String,
        content: String,
        createdAt: Long,
        location: LocationSnapshot?
    ): NoteFragmentEntity {
        val fragment = NoteFragmentEntity(
            id = UUID.randomUUID().toString(),
            draftKey = draftKey,
            content = content,
            createdAt = createdAt,
            updatedAt = createdAt,
            createdLatitude = location?.latitude,
            createdLongitude = location?.longitude,
            createdAddress = location?.address,
            sortOrder = noteDao.nextDraftSortOrder(draftKey)
        )
        noteDao.insertFragment(fragment)
        return fragment
    }

    suspend fun updateFragment(
        id: String,
        content: String,
        updatedAt: Long,
        location: LocationSnapshot?
    ) {
        noteDao.updateFragmentContent(
            id = id,
            content = content,
            updatedAt = updatedAt,
            latitude = location?.latitude,
            longitude = location?.longitude,
            address = location?.address
        )
    }

    suspend fun updateFragmentCreatedLocation(
        id: String,
        location: LocationSnapshot
    ) = noteDao.updateFragmentCreatedLocation(
        id = id,
        latitude = location.latitude,
        longitude = location.longitude,
        address = location.address
    )

    suspend fun updateFragmentUpdatedLocation(
        id: String,
        location: LocationSnapshot
    ) = noteDao.updateFragmentUpdatedLocation(
        id = id,
        latitude = location.latitude,
        longitude = location.longitude,
        address = location.address
    )

    suspend fun deleteDraftFragment(id: String) = noteDao.deleteDraftFragment(id)

    suspend fun reorderDraftFragments(idsInOrder: List<String>) {
        idsInOrder.forEachIndexed { index, id ->
            noteDao.updateFragmentOrder(id, index)
        }
    }

    suspend fun saveDraftAsGroup(
        draftKey: String,
        createdAt: Long,
        location: LocationSnapshot?
    ): NoteEntity {
        return database.withTransaction {
            // Read, compose, insert and assign in one transaction so the group summary
            // and its fragments always represent exactly the same database snapshot.
            val fragments = noteDao.getDraftFragments(draftKey)
                .filter { it.content.isNotBlank() }
            require(fragments.isNotEmpty()) { "请先添加内容" }

            val content = fragments.joinToString("\n\n") { it.content.trim() }
            val note = NoteEntity(
                id = UUID.randomUUID().toString(),
                content = content,
                title = NoteTitleGenerator.create(content),
                createdAt = createdAt,
                latitude = location?.latitude,
                longitude = location?.longitude,
                address = location?.address
            )
            noteDao.deleteBlankDraftFragments(draftKey)
            noteDao.insert(note)
            noteDao.assignDraftFragmentsToGroup(draftKey, note.id)
            note
        }
    }

    suspend fun getFragmentsByGroup(groupId: String): List<NoteFragmentEntity> =
        noteDao.getFragmentsByGroup(groupId)

    suspend fun save(
        content: String,
        createdAt: Long,
        location: LocationSnapshot?
    ): NoteEntity {
        require(content.isNotBlank()) { "记录内容不能为空" }
        val note = NoteEntity(
            id = UUID.randomUUID().toString(),
            content = content,
            title = NoteTitleGenerator.create(content),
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
}
