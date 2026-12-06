package com.junctioner.quicknotes.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.junctioner.quicknotes.viewmodel.NotesViewModel

@Composable
fun SettingsScreen(viewModel: NotesViewModel) {
    val config by viewModel.giteeConfig.collectAsState()
    val pendingCount by viewModel.unpushedCount.collectAsState()
    val lastPushedAt by viewModel.lastPushedAt.collectAsState()
    val pushStatus by viewModel.pushStatus.collectAsState()
    val isPushing by viewModel.isPushing.collectAsState()
    val saveVersion by viewModel.settingsSaveVersion.collectAsState()

    var repositoryUrl by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var branch by remember { mutableStateOf("main") }
    var token by remember { mutableStateOf("") }

    LaunchedEffect(config) {
        repositoryUrl = config.repositoryUrl
        username = config.username
        branch = config.branch
    }
    LaunchedEffect(saveVersion) {
        if (saveVersion > 0) token = ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Gitee 连接配置")
        OutlinedTextField(
            value = repositoryUrl,
            onValueChange = { repositoryUrl = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("仓库 HTTPS 地址") },
            placeholder = { Text("https://gitee.com/用户名/仓库名.git") },
            singleLine = true
        )
        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Gitee 用户名") },
            singleLine = true
        )
        OutlinedTextField(
            value = token,
            onValueChange = { token = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("访问 Token") },
            placeholder = {
                Text(if (config.tokenConfigured) "已保存 Token；留空则保持不变" else "输入 Gitee 个人访问令牌")
            },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true
        )
        if (config.tokenConfigured) {
            Text("Token 已使用 Android Keystore 加密保存")
            OutlinedButton(
                onClick = {
                    viewModel.clearGiteeToken()
                    token = ""
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("清除已保存 Token")
            }
        }
        OutlinedTextField(
            value = branch,
            onValueChange = { branch = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("目标分支") },
            placeholder = { Text("main") },
            singleLine = true
        )
        Button(
            onClick = {
                viewModel.saveGiteeSettings(
                    repositoryUrl = repositoryUrl,
                    username = username,
                    branch = branch.ifBlank { "main" },
                    token = token
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("保存配置")
        }

        Text("本地待推送：$pendingCount 条")
        val lastPushLabel = lastPushedAt?.let {
            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
                .withZone(java.time.ZoneId.systemDefault())
                .format(java.time.Instant.ofEpochMilli(it))
        } ?: "暂无成功记录"
        Text("最近成功 Push：$lastPushLabel")
        Button(
            onClick = { viewModel.pushToGitee() },
            // Pending count is a runtime result, not a connection prerequisite. Keep Push
            // clickable with a valid configuration so the ViewModel can explain when there
            // are no committed notes waiting to be pushed.
            enabled = !isPushing && config.repositoryUrl.isNotBlank() &&
                config.username.isNotBlank() && config.tokenConfigured,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isPushing) "正在 Push…" else "批量 Push")
        }
        Text(pushStatus)
        Text("Push 仅上传已 Commit 的记录；远程分支有冲突时会停止，不会强制覆盖。")
    }
}
