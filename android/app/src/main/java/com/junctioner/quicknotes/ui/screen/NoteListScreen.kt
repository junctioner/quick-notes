package com.junctioner.quicknotes.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.junctioner.quicknotes.data.database.NoteEntity
import com.junctioner.quicknotes.viewmodel.NotesViewModel

private val ListCanvas = Color(0xFFF4F7FB)
private val ListInk = Color(0xFF303943)
private val ListMuted = Color(0xFF8796A7)

@Composable
fun NoteListScreen(
    viewModel: NotesViewModel,
    onOpenNote: (String) -> Unit
) {
    val notes by viewModel.notes.collectAsState()

    if (notes.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().background(ListCanvas).padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("还没有便签", color = ListInk, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                Text("记录下的灵感会出现在这里", color = ListMuted, fontSize = 13.sp)
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(ListCanvas),
            contentPadding = PaddingValues(horizontal = 15.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("全部便签", color = ListInk, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                    Text("  " + notes.size, color = ListMuted, fontSize = 12.sp)
                }
            }
            items(notes, key = { it.id }) { note ->
                NoteListItem(note = note, viewModel = viewModel, onClick = { onOpenNote(note.id) })
            }
        }
    }
}

@Composable
private fun NoteListItem(note: NoteEntity, viewModel: NotesViewModel, onClick: () -> Unit) {
    val fragments by viewModel.observeFragmentsByGroup(note.id).collectAsState(initial = emptyList())
    val location = note.address
        ?: if (note.latitude != null && note.longitude != null) {
            "${note.latitude}, ${note.longitude}"
        } else {
            "未记录位置"
        }

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE7EDF5))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // 第一行：记录时间
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatDateTime(note.createdAt),
                    color = ListMuted,
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${fragments.size} 个内容块",
                    color = ListMuted,
                    fontSize = 10.sp
                )
            }

            // 第二行：记录正文，不再用自动生成的标题替代内容
            Text(
                text = note.content,
                color = ListInk,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            // 第三行：优先显示地址，其次显示经纬度
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = "位置",
                    tint = ListMuted
                )
                Text(
                    text = location,
                    color = ListMuted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
