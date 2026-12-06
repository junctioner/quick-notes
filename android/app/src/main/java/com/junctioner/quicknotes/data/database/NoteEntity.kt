package com.junctioner.quicknotes.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String,
    val content: String,
    val title: String,
    val createdAt: Long,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val address: String? = null,
    val markdownStatus: String = "PENDING",
    val gitStatus: String = "PENDING",
    val commitHash: String? = null,
    val pushedAt: Long? = null,
    val lastError: String? = null
)
