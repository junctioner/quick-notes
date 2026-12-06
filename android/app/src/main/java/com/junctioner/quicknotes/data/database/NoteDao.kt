package com.junctioner.quicknotes.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(note: NoteEntity)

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
