package com.junctioner.quicknotes.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.junctioner.quicknotes.viewmodel.NotesViewModel

@Composable
fun RecordScreen(
    viewModel: NotesViewModel,
    onSaved: () -> Unit,
    onError: (String) -> Unit
) {
    var content by rememberSaveable { mutableStateOf("") }
    var isSaving by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OutlinedTextField(
            value = content,
            onValueChange = { content = it },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            placeholder = { Text("记录此刻……") },
            supportingText = { Text("想到什么，马上记下来") },
            minLines = 5
        )

        Button(
            onClick = {
                isSaving = true
                viewModel.save(
                    content = content,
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
            },
            enabled = content.isNotBlank() && !isSaving,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isSaving) {
                CircularProgressIndicator()
            } else {
                Text("保存")
            }
        }
    }
}
