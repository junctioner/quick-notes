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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lightbulb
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.junctioner.quicknotes.viewmodel.NotesViewModel

private val IdeaBlue = Color(0xFF287CF0)
private val IdeaInk = Color(0xFF19365F)
private val IdeaMuted = Color(0xFF8493A9)
private val IdeaGold = Color(0xFFFFB928)
private val IdeaCanvas = Color(0xFFF4F7FF)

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
        // Whether permission was granted or denied, saving must continue.
        performSave()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(IdeaCanvas)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF4EA2FF), Color(0xFF1767DB))
                        ),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Lightbulb,
                    contentDescription = "灵感灯泡",
                    tint = Color(0xFFFFE28A),
                    modifier = Modifier.size(31.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "随手记",
                    color = IdeaInk,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "灵感一现，随手记下。",
                    color = IdeaMuted,
                    fontSize = 13.sp
                )
            }
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = IdeaGold,
                modifier = Modifier.size(25.dp)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "捕捉此刻的灵光",
                color = IdeaInk,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "一个念头、一句话，先记下来再慢慢整理。",
                color = IdeaMuted,
                fontSize = 14.sp
            )
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = IdeaGold,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = "新灵感",
                        color = IdeaInk,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "想到什么，就写什么",
                        color = IdeaMuted,
                        fontSize = 12.sp
                    )
                }

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    placeholder = {
                        Text(
                            text = "记录你的灵感……\n\n此刻突然想到什么？\n先把它留住。",
                            color = Color(0xFFADB8C9),
                            lineHeight = 25.sp
                        )
                    },
                    supportingText = {
                        Text(
                            text = "保存时尝试记录时间和位置；不授权定位也可以保存",
                            color = IdeaMuted,
                            fontSize = 11.sp
                        )
                    },
                    minLines = 7,
                    shape = RoundedCornerShape(18.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFFFAFCFF),
                        unfocusedContainerColor = Color(0xFFFAFCFF),
                        focusedIndicatorColor = Color(0xFF9CC8FF),
                        unfocusedIndicatorColor = Color(0xFFE6EDF7),
                        cursorColor = IdeaBlue
                    )
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(IdeaGold, CircleShape)
                    )
                    Text(
                        text = "不必完美，记录下来就是好想法的开始",
                        color = IdeaMuted,
                        fontSize = 12.sp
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
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = IdeaBlue,
                disabledContainerColor = Color(0xFFB8CBE4)
            )
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(21.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = Color(0xFFFFE28A),
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.size(9.dp))
                Text(
                    text = "保存这道灵光",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
    }
}
