package com.junctioner.quicknotes.data.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * An independently editable content block.
 *
 * A null groupId means the block is still in the current unsaved draft.
 * draftKey keeps draft blocks grouped together until the user saves them as a note group.
 */
@Entity(
    tableName = "note_fragments",
    indices = [
        Index(value = ["groupId"]),
        Index(value = ["draftKey"]),
        Index(value = ["groupId", "sortOrder"])
    ]
)
data class NoteFragmentEntity(
    @PrimaryKey val id: String,
    val groupId: String? = null,
    val draftKey: String,
    val content: String,
    val createdAt: Long,
    val updatedAt: Long,
    val createdLatitude: Double? = null,
    val createdLongitude: Double? = null,
    val createdAddress: String? = null,
    val updatedLatitude: Double? = null,
    val updatedLongitude: Double? = null,
    val updatedAddress: String? = null,
    val sortOrder: Int = 0
)
