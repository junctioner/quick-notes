package com.junctioner.quicknotes.ui.screen

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
    val context = LocalContext.current
    var content by rememberSaveable { mutableStateOf("") }
    var isSaving by rememberSaveable { mutableStateOf(false) }
    val latestContent by rememberUpdatedState(content)

    fun performSave() {
        if (latestContent.isBlank() || isSaving) return
        isSaving = true
        viewModel.save(
            content = latestContent,
            onSaved = {
                content = ""
                isSaving = false
                onSaved()
            },
            onError = { message ->
                isSaving = false
                onError(message)
            }
        )
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        performSave()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NoteCanvas)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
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
            }
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = "灵感",
                tint = NoteBlue,
                modifier = Modifier.size(23.dp)
            )
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 17.dp, vertical = 15.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(NoteBlue, CircleShape)
                    )
                    Text(
                        text = "新建便签",
                        color = NoteInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(text = "现在", color = NoteMuted, fontSize = 12.sp)
                }

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    placeholder = {
                        Text(
                            text = "记录你的灵感……",
                            color = Color(0xFFB8C0C9),
                            fontSize = 15.sp
                        )
                    },
                    minLines = 8,
                    shape = RoundedCornerShape(9.dp),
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

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = NoteMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "保存时记录时间与位置（可选）",
                        color = NoteMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }

        Button(
            onClick = {
                val fineGranted = context.checkSelfPermission(
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
                val coarseGranted = context.checkSelfPermission(
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
                if (fineGranted || coarseGranted) {
                    performSave()
                } else {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            },
            enabled = content.isNotBlank() && !isSaving,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 2.dp,
                pressedElevation = 0.dp,
                disabledElevation = 0.dp
            ),
            colors = ButtonDefaults.buttonColors(
                containerColor = NoteBlue,
                contentColor = Color.White,
                disabledContainerColor = Color(0xFFDCE7F2),
                disabledContentColor = Color(0xFF8799AC)
            )
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(19.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Text("保存便签", fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}
