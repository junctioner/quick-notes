package com.junctioner.quicknotes.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(note: NoteEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertFragment(fragment: NoteFragmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFragments(fragments: List<NoteFragmentEntity>)

    @Query("SELECT * FROM note_fragments WHERE draftKey = :draftKey AND groupId IS NULL ORDER BY sortOrder ASC, createdAt ASC")
    fun observeDraftFragments(draftKey: String): Flow<List<NoteFragmentEntity>>

    @Query("SELECT * FROM note_fragments WHERE groupId = :groupId ORDER BY sortOrder ASC, createdAt ASC")
    fun observeFragmentsByGroup(groupId: String): Flow<List<NoteFragmentEntity>>

    @Query("SELECT * FROM note_fragments WHERE groupId = :groupId ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getFragmentsByGroup(groupId: String): List<NoteFragmentEntity>

    @Query("SELECT * FROM note_fragments WHERE draftKey = :draftKey AND groupId IS NULL ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getDraftFragments(draftKey: String): List<NoteFragmentEntity>

    @Query("UPDATE note_fragments SET content = :content, updatedAt = :updatedAt, updatedLatitude = COALESCE(:latitude, updatedLatitude), updatedLongitude = COALESCE(:longitude, updatedLongitude), updatedAddress = COALESCE(:address, updatedAddress) WHERE id = :id AND groupId IS NULL")
    suspend fun updateFragmentContent(
        id: String,
        content: String,
        updatedAt: Long,
        latitude: Double?,
        longitude: Double?,
        address: String?
    )

    @Query("DELETE FROM note_fragments WHERE id = :id AND groupId IS NULL")
    suspend fun deleteDraftFragment(id: String)

    @Query("UPDATE note_fragments SET createdLatitude = :latitude, createdLongitude = :longitude, createdAddress = :address WHERE id = :id AND groupId IS NULL")
    suspend fun updateFragmentCreatedLocation(
        id: String,
        latitude: Double,
        longitude: Double,
        address: String?
    )

    @Query("UPDATE note_fragments SET updatedLatitude = :latitude, updatedLongitude = :longitude, updatedAddress = :address WHERE id = :id AND groupId IS NULL")
    suspend fun updateFragmentUpdatedLocation(
        id: String,
        latitude: Double,
        longitude: Double,
        address: String?
    )

    @Query("DELETE FROM note_fragments WHERE draftKey = :draftKey AND groupId IS NULL AND TRIM(content) = ''")
    suspend fun deleteBlankDraftFragments(draftKey: String)

    @Query("UPDATE note_fragments SET groupId = :groupId WHERE draftKey = :draftKey AND groupId IS NULL")
    suspend fun assignDraftFragmentsToGroup(draftKey: String, groupId: String)

    @Transaction
    suspend fun insertNoteAndAssignDraftFragments(
        note: NoteEntity,
        draftKey: String
    ) {
        insert(note)
        assignDraftFragmentsToGroup(draftKey, note.id)
    }

    @Query("UPDATE note_fragments SET sortOrder = :sortOrder WHERE id = :id AND groupId IS NULL")
    suspend fun updateFragmentOrder(id: String, sortOrder: Int)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM note_fragments WHERE draftKey = :draftKey AND groupId IS NULL")
    suspend fun nextDraftSortOrder(draftKey: String): Int

    @Query("SELECT * FROM notes ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<NoteEntity?>

    @Query("SELECT COUNT(*) FROM notes WHERE gitStatus = 'COMMITTED' AND pushedAt IS NULL")
    fun observeUnpushedCount(): Flow<Int>

    @Query("SELECT * FROM notes WHERE gitStatus = 'COMMITTED' AND pushedAt IS NULL ORDER BY createdAt ASC")
    suspend fun getUnpushedCommittedNotes(): List<NoteEntity>

    @Query("UPDATE notes SET pushedAt = :pushedAt WHERE id IN (:ids) AND gitStatus = 'COMMITTED'")
    suspend fun markPushed(ids: List<String>, pushedAt: Long)

    @Query("SELECT MAX(pushedAt) FROM notes WHERE pushedAt IS NOT NULL")
    fun observeLastPushedAt(): Flow<Long?>

    @Query("SELECT COUNT(*) FROM notes")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM notes WHERE markdownStatus != 'GENERATED' OR gitStatus != 'COMMITTED' ORDER BY createdAt ASC")
    suspend fun getPendingExports(): List<NoteEntity>

    @Query("""
        UPDATE notes
        SET markdownStatus = :markdownStatus,
            gitStatus = :gitStatus,
            commitHash = :commitHash,
            lastError = :lastError
        WHERE id = :id
    """)
    suspend fun updateExportState(
        id: String,
        markdownStatus: String,
        gitStatus: String,
        commitHash: String?,
        lastError: String?
    )
}
