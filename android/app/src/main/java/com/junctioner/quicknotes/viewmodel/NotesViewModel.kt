package com.junctioner.quicknotes.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.junctioner.quicknotes.data.database.NoteEntity
import com.junctioner.quicknotes.data.database.QuickNotesDatabase
import com.junctioner.quicknotes.data.location.LocationCapture
import com.junctioner.quicknotes.data.repository.NoteRepository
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

    val notes = repository.notes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    fun observeNote(id: String): Flow<NoteEntity?> = repository.observeNote(id)

    fun save(content: String, onSaved: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val createdAt = System.currentTimeMillis()
            try {
                val location = locationCapture.capture()
                withContext(Dispatchers.IO) {
                    repository.save(content, createdAt, location)
                }
                onSaved()
            } catch (error: Exception) {
                onError(error.message ?: "保存失败，请重试")
            }
        }
    }
}
