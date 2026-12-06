package com.junctioner.quicknotes.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Gitee 连接配置")
        OutlinedTextField(
            value = "",
            onValueChange = {},
            modifier = Modifier.fillMaxWidth(),
            label = { Text("仓库 HTTPS 地址") },
            placeholder = { Text("https://gitee.com/用户名/仓库名.git") },
            enabled = false,
            singleLine = true
        )
        OutlinedTextField(
            value = "",
            onValueChange = {},
            modifier = Modifier.fillMaxWidth(),
            label = { Text("访问 Token") },
            visualTransformation = PasswordVisualTransformation(),
            enabled = false,
            singleLine = true
        )
        OutlinedTextField(
            value = "main",
            onValueChange = {},
            modifier = Modifier.fillMaxWidth(),
            label = { Text("目标分支") },
            enabled = false,
            singleLine = true
        )
        Text("本地待推送：—")
        Button(
            onClick = {},
            enabled = false,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("批量 Push（M5 接入）")
        }
        Text("配置保存和远程同步将在后续阶段实现。")
    }
}
