package com.junctioner.quicknotes.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.junctioner.quicknotes.data.database.NoteEntity
import com.junctioner.quicknotes.viewmodel.NotesViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NoteDetailScreen(
    noteId: String,
    viewModel: NotesViewModel
) {
    val note by viewModel.observeNote(noteId).collectAsState(initial = null)

    if (note == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("正在读取记录…", style = MaterialTheme.typography.bodyLarge)
        }
    } else {
        NoteDetailContent(note = note!!)
    }
}

@Composable
private fun NoteDetailContent(note: NoteEntity) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = formatDateTime(note.createdAt),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = note.content,
            style = MaterialTheme.typography.bodyLarge
        )
        val locationText = note.address
            ?: if (note.latitude != null && note.longitude != null) {
                "${note.latitude}, ${note.longitude}"
            } else {
                "未记录位置"
            }
        Text(
            text = locationText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

internal fun formatDateTime(timestamp: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(timestamp))
