package com.junctioner.quicknotes.ui.screen

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.junctioner.quicknotes.viewmodel.NotesViewModel

private val NoteBlue = Color(0xFF397FCB)
private val NoteInk = Color(0xFF303943)
private val NoteMuted = Color(0xFF9AA3AD)
private val NoteCanvas = Color(0xFFF4F7FB)
private val NoteLine = Color(0xFFE4EBF3)

@Composable
fun RecordScreen(
    viewModel: NotesViewModel,
    onSaved: () -> Unit,
    onError: (String) -> Unit
) {
    val fragments by viewModel.draftFragments.collectAsState()
    val isArchiving by viewModel.isArchiving.collectAsState()
    var isSaving by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    var hasLocationPermission by rememberSaveable {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasLocationPermission = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (!hasLocationPermission) onError("未授权地点权限，便签仍可正常保存，只是不记录地点")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NoteCanvas)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "随手记",
                    color = NoteInk,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "把一闪而过的想法留下来",
                    color = NoteMuted,
                    fontSize = 12.sp
                )
                if (!hasLocationPermission) {
                    TextButton(
                        onClick = {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    ) {
                        Text("开启地点记录", color = NoteBlue, fontSize = 12.sp)
                    }
                }
            }
        }

        Card(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 15.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "新建便签",
                        color = NoteInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "归档",
                        color = if (fragments.any { it.content.isNotBlank() }) NoteBlue else NoteMuted,
                        fontSize = 13.sp
                    )
                    IconButton(
                        onClick = {
                            if (!isArchiving && !isSaving && fragments.any { it.content.isNotBlank() }) {
                                isSaving = true
                                viewModel.saveDraftAsGroup(
                                    onSaved = {
                                        isSaving = false
                                        onSaved()
                                    },
                                    onError = { message ->
                                        isSaving = false
                                        onError(message)
                                    }
                                )
                            }
                        },
                        enabled = !isArchiving && !isSaving && fragments.any { it.content.isNotBlank() }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Save,
                            contentDescription = "归档",
                            tint = if (fragments.any { it.content.isNotBlank() }) NoteBlue else NoteMuted,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }

                if (fragments.isEmpty()) {
                    Text(
                        text = "添加一个内容块，开始记录灵感",
                        color = NoteMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 18.dp)
                    )
                }

                fragments.forEachIndexed { index, fragment ->
                    var editorText by rememberSaveable(fragment.id) {
                        mutableStateOf(fragment.content)
                    }
                    LaunchedEffect(fragment.content) {
                        if (fragment.content != editorText) editorText = fragment.content
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "内容块 ${index + 1}",
                                color = NoteMuted,
                                fontSize = 11.sp,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    if (index > 0) {
                                        val reordered = fragments.map { it.id }.toMutableList()
                                        val previous = reordered[index - 1]
                                        reordered[index - 1] = reordered[index]
                                        reordered[index] = previous
                                        viewModel.reorderDraftFragments(reordered)
                                    }
                                },
                                enabled = !isArchiving && index > 0,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ArrowUpward,
                                    contentDescription = "上移内容块",
                                    tint = if (index > 0) NoteMuted else NoteLine,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (index < fragments.lastIndex) {
                                        val reordered = fragments.map { it.id }.toMutableList()
                                        val next = reordered[index + 1]
                                        reordered[index + 1] = reordered[index]
                                        reordered[index] = next
                                        viewModel.reorderDraftFragments(reordered)
                                    }
                                },
                                enabled = !isArchiving && index < fragments.lastIndex,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ArrowDownward,
                                    contentDescription = "下移内容块",
                                    tint = if (index < fragments.lastIndex) NoteMuted else NoteLine,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            IconButton(
                                onClick = { viewModel.deleteDraftFragment(fragment.id) },
                                enabled = !isArchiving,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "删除内容块",
                                    tint = NoteMuted,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        OutlinedTextField(
                            value = editorText,
                            onValueChange = { value ->
                                editorText = value
                                viewModel.updateFragment(fragment.id, value, onError)
                            },
                            enabled = !isArchiving,
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                Text(
                                    text = "记录你的灵感……",
                                    color = Color(0xFFB8C0C9),
                                    fontSize = 14.sp
                                )
                            },
                            minLines = 4,
                            shape = RoundedCornerShape(10.dp),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                focusedIndicatorColor = NoteLine,
                                unfocusedIndicatorColor = NoteLine,
                                focusedTextColor = NoteInk,
                                unfocusedTextColor = NoteInk,
                                cursorColor = NoteBlue
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.addFragment(onError = onError) },
                        enabled = !isArchiving
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "添加内容块",
                            tint = NoteBlue
                        )
                    }
                    Text(
                        text = "添加内容块",
                        color = NoteBlue,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}
