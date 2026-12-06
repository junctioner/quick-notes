package com.junctioner.quicknotes.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.junctioner.quicknotes.data.database.NoteEntity
import com.junctioner.quicknotes.data.database.NoteFragmentEntity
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
    val fragments by viewModel.observeFragmentsByGroup(noteId).collectAsState(initial = emptyList())

    if (note == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("正在读取记录…", style = MaterialTheme.typography.bodyLarge)
        }
    } else {
        NoteDetailContent(note = note!!, fragments = fragments)
    }
}

@Composable
private fun NoteDetailContent(
    note: NoteEntity,
    fragments: List<NoteFragmentEntity>
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            horizontal = 18.dp,
            vertical = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "便签组 · ${fragments.size} 个内容块",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "保存时间：${formatDateTime(note.createdAt)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 5.dp)
            )
        }

        if (fragments.isEmpty()) {
            item {
                Text(note.content, style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            items(fragments, key = { it.id }) { fragment ->
                FragmentDetailCard(fragment)
            }
        }
    }
}

@Composable
private fun FragmentDetailCard(fragment: NoteFragmentEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(
                text = fragment.content,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = "创建：${formatDateTime(fragment.createdAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "修改：${formatDateTime(fragment.updatedAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val createdPlace = fragment.createdAddress ?: coordinateText(
                fragment.createdLatitude, fragment.createdLongitude
            )
            val updatedPlace = fragment.updatedAddress ?: coordinateText(
                fragment.updatedLatitude, fragment.updatedLongitude
            )
            Text(
                text = "创建地点：${createdPlace ?: "未记录"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "修改地点：${updatedPlace ?: "未记录"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun coordinateText(latitude: Double?, longitude: Double?): String? =
    if (latitude != null && longitude != null) "$latitude, $longitude" else null

internal fun formatDateTime(timestamp: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(timestamp))
