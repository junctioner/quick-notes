package com.junctioner.quicknotes.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.junctioner.quicknotes.data.database.NoteEntity
import com.junctioner.quicknotes.data.database.QuickNotesDatabase
import com.junctioner.quicknotes.data.git.NoteExportService
import com.junctioner.quicknotes.data.location.LocationCapture
import com.junctioner.quicknotes.data.repository.NoteRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class NotesViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = NoteRepository(
        QuickNotesDatabase.getInstance(application).noteDao()
    )
    private val locationCapture = LocationCapture(application)
    private val exportService = NoteExportService(application)

    val notes = repository.notes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    init {
        retryPendingExports()
    }

    fun observeNote(id: String): Flow<NoteEntity?> = repository.observeNote(id)

    fun save(content: String, onSaved: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val createdAt = System.currentTimeMillis()
            try {
                val location = locationCapture.capture()
                val note = withContext(Dispatchers.IO) {
                    repository.save(content, createdAt, location)
                }
                // Room is the save boundary: the user can continue immediately.
                onSaved()
                withContext(Dispatchers.IO) {
                    exportNote(note)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                onError(error.message ?: "保存失败，请重试")
            }
        }
    }

    private fun retryPendingExports() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.getPendingExports().forEach { note ->
                exportNote(note)
            }
        }
    }

    private suspend fun exportNote(note: NoteEntity) {
        val result = try {
            exportService.export(note)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            null
        }

        if (result == null) {
            repository.updateExportState(
                id = note.id,
                markdownStatus = "ERROR",
                gitStatus = "ERROR",
                commitHash = null,
                lastError = "Markdown 导出失败，请稍后重试"
            )
        } else {
            repository.updateExportState(
                id = note.id,
                markdownStatus = result.markdownStatus,
                gitStatus = result.gitStatus,
                commitHash = result.commitHash,
                lastError = result.error
            )
        }
    }
}
