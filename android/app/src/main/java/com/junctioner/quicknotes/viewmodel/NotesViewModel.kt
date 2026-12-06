package com.junctioner.quicknotes.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.junctioner.quicknotes.data.database.NoteEntity
import com.junctioner.quicknotes.data.database.NoteFragmentEntity
import com.junctioner.quicknotes.data.database.QuickNotesDatabase
import com.junctioner.quicknotes.data.git.NoteExportService
import com.junctioner.quicknotes.data.location.LocationCapture
import com.junctioner.quicknotes.data.repository.NoteRepository
import com.junctioner.quicknotes.data.settings.GiteeConfig
import com.junctioner.quicknotes.data.settings.GiteeSettingsStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class NotesViewModel(application: Application) : AndroidViewModel(application) {
    private val fragmentLocationJobs = mutableMapOf<String, Job>()
    private val pendingFragmentContent = mutableMapOf<String, String>()
    private val _isArchiving = MutableStateFlow(false)
    val isArchiving = _isArchiving
    private val database = QuickNotesDatabase.getInstance(application)
    private val repository = NoteRepository(database)
    private val locationCapture = LocationCapture(application)
    private val exportService = NoteExportService(application)
    private val giteeSettingsStore = GiteeSettingsStore(application)

    private val _giteeConfig = MutableStateFlow(GiteeConfig())
    val giteeConfig = _giteeConfig

    private val _settingsSaveVersion = MutableStateFlow(0)
    val settingsSaveVersion = _settingsSaveVersion

    private val _pushStatus = MutableStateFlow("尚未同步")
    val pushStatus = _pushStatus

    private val _isPushing = MutableStateFlow(false)
    val isPushing = _isPushing

    val unpushedCount = repository.unpushedCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = 0
    )

    val lastPushedAt = repository.lastPushedAt.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    val notes = repository.notes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    companion object {
        const val ACTIVE_DRAFT_KEY = "active-draft"
    }

    val draftFragments = repository.observeDraftFragments(ACTIVE_DRAFT_KEY).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    fun observeFragmentsByGroup(groupId: String): Flow<List<NoteFragmentEntity>> =
        repository.observeFragmentsByGroup(groupId)

    fun addFragment(initialContent: String = "", onError: (String) -> Unit = {}) {
        if (_isArchiving.value) return
        viewModelScope.launch {
            try {
                if (_isArchiving.value) return@launch
                // Persist the new block immediately; reverse geocoding must not delay editing.
                val fragment = withContext(Dispatchers.IO) {
                    repository.addFragment(
                        draftKey = ACTIVE_DRAFT_KEY,
                        content = initialContent,
                        createdAt = System.currentTimeMillis(),
                        location = null
                    )
                }
                val location = locationCapture.capture()
                if (location != null && !_isArchiving.value) {
                    withContext(Dispatchers.IO) {
                        repository.updateFragment(
                            id = fragment.id,
                            content = fragment.content,
                            updatedAt = fragment.createdAt,
                            location = location
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                onError(error.message ?: "添加内容块失败")
            }
        }
    }

    fun updateFragment(
        id: String,
        content: String,
        onError: (String) -> Unit = {}
    ) {
        if (_isArchiving.value) return
        pendingFragmentContent[id] = content
        fragmentLocationJobs[id]?.cancel()
        fragmentLocationJobs[id] = viewModelScope.launch {
            try {
                val updatedAt = System.currentTimeMillis()
                // Persist text immediately; location lookup runs only after typing pauses.
                withContext(Dispatchers.IO) {
                    repository.updateFragment(
                        id = id,
                        content = content,
                        updatedAt = updatedAt,
                        location = null
                    )
                }
                delay(900)
                val location = locationCapture.capture()
                if (location != null) {
                    withContext(Dispatchers.IO) {
                        repository.updateFragment(
                            id = id,
                            content = content,
                            updatedAt = updatedAt,
                            location = location
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                onError(error.message ?: "内容自动保存失败")
            }
        }
    }

    fun deleteDraftFragment(id: String, onError: (String) -> Unit = {}) {
        if (_isArchiving.value) return
        fragmentLocationJobs.remove(id)?.cancel()
        pendingFragmentContent.remove(id)
        viewModelScope.launch(Dispatchers.IO) {
            if (_isArchiving.value) return@launch
            try {
                repository.deleteDraftFragment(id)
            } catch (cancelled: CancellationException) {
                onError(cancelled.message ?: "删除内容块失败")
            } catch (error: Exception) {
                onError(error.message ?: "删除内容块失败")
            }
        }
    }

    fun reorderDraftFragments(idsInOrder: List<String>) {
        if (_isArchiving.value) return
        viewModelScope.launch(Dispatchers.IO) {
            if (_isArchiving.value) return@launch
            repository.reorderDraftFragments(idsInOrder)
        }
    }

    fun saveDraftAsGroup(onSaved: () -> Unit, onError: (String) -> Unit) {
        if (_isArchiving.value) return
        _isArchiving.value = true
        viewModelScope.launch {
            try {
                // Flush the latest text values synchronously before archiving. This closes
                // the race where the user taps Archive before an autosave coroutine finishes.
                fragmentLocationJobs.values.forEach { it.cancel() }
                fragmentLocationJobs.clear()
                val latestContent = pendingFragmentContent.toMap()
                withContext(Dispatchers.IO) {
                    latestContent.forEach { (id, content) ->
                        repository.updateFragment(
                            id = id,
                            content = content,
                            updatedAt = System.currentTimeMillis(),
                            location = null
                        )
                    }
                }
                val location = locationCapture.capture()
                val note = withContext(Dispatchers.IO) {
                    repository.saveDraftAsGroup(
                        draftKey = ACTIVE_DRAFT_KEY,
                        createdAt = System.currentTimeMillis(),
                        location = location
                    )
                }
                latestContent.keys.forEach { pendingFragmentContent.remove(it) }
                onSaved()
                withContext(Dispatchers.IO) { exportNote(note) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                onError(error.message ?: "归档失败，草稿已保留，请重试")
            } finally {
                _isArchiving.value = false
            }
        }
    }

    init {
        _giteeConfig.value = runCatching { giteeSettingsStore.loadConfig() }
            .getOrDefault(GiteeConfig())
        retryPendingExports()
    }

    fun saveGiteeSettings(
        repositoryUrl: String,
        username: String,
        branch: String,
        token: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                require(repositoryUrl.startsWith("https://gitee.com/", ignoreCase = true)) {
                    "请输入 Gitee HTTPS 仓库地址"
                }
                require(username.isNotBlank()) { "请填写 Gitee 用户名" }
                require(org.eclipse.jgit.lib.Repository.isValidRefName(
                    "refs/heads/${branch.ifBlank { "main" }}"
                )) { "目标分支名称无效" }
                giteeSettingsStore.saveConfig(repositoryUrl, username, branch, token)
                _giteeConfig.value = giteeSettingsStore.loadConfig()
                _settingsSaveVersion.value += 1
                _pushStatus.value = "Gitee 配置已安全保存"
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _pushStatus.value = error.message ?: "配置保存失败"
            }
        }
    }

    fun clearGiteeToken() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                giteeSettingsStore.clearToken()
                _giteeConfig.value = giteeSettingsStore.loadConfig()
                _pushStatus.value = "Token 已清除"
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _pushStatus.value = error.message ?: "清除 Token 失败"
            }
        }
    }

    fun pushToGitee() {
        if (_isPushing.value) return
        viewModelScope.launch {
            _isPushing.value = true
            _pushStatus.value = "正在连接 Gitee…"
            try {
                val credentials = withContext(Dispatchers.IO) {
                    giteeSettingsStore.loadCredentials()
                }
                val pending = withContext(Dispatchers.IO) {
                    repository.getUnpushedCommittedNotes()
                }
                if (pending.isEmpty()) {
                    _pushStatus.value = "没有待推送记录"
                    return@launch
                }

                val result = withContext(Dispatchers.IO) {
                    exportService.pushToGitee(
                        repositoryUrl = credentials.repositoryUrl,
                        username = credentials.username,
                        token = credentials.token,
                        branch = credentials.branch,
                        pendingNotes = pending
                    )
                }
                withContext(Dispatchers.IO) {
                    if (result.pushedNoteIds.isNotEmpty()) {
                        repository.markPushed(
                            ids = result.pushedNoteIds,
                            pushedAt = result.pushedAt
                        )
                    }
                }
                _pushStatus.value = if (result.pushedNoteIds.isNotEmpty()) {
                    "Push 成功：${result.pushedNoteIds.size} 条记录，分支 ${result.branch}"
                } else {
                    "分支 Push 成功，但该分支不包含待推送记录；请检查目标分支"
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: LinkageError) {
                _pushStatus.value = "Git 运行环境不兼容：${error.message ?: error.javaClass.simpleName}"
            } catch (error: Exception) {
                _pushStatus.value = error.message ?: "Push 失败；本地记录未受影响"
            } finally {
                _isPushing.value = false
            }
        }
    }

    fun observeNote(id: String): Flow<NoteEntity?> = repository.observeNote(id)

    fun save(content: String, onSaved: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val createdAt = System.currentTimeMillis()
            try {
                val location = locationCapture.capture()
                val note = withContext(Dispatchers.IO) {
                    repository.save(content, createdAt, location)
                }
                // Room is the save boundary: the user can continue immediately.
                onSaved()
                withContext(Dispatchers.IO) {
                    exportNote(note)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                onError(error.message ?: "保存失败，请重试")
            }
        }
    }

    private fun retryPendingExports() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.getPendingExports().forEach { note ->
                exportNote(note)
            }
        }
    }

    private suspend fun exportNote(note: NoteEntity) {
        val result = try {
            val fragments = withContext(Dispatchers.IO) { repository.getFragmentsByGroup(note.id) }
            exportService.export(note, fragments)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            null
        }

        if (result == null) {
            repository.updateExportState(
                id = note.id,
                markdownStatus = "ERROR",
                gitStatus = "ERROR",
                commitHash = null,
                lastError = "Markdown 导出失败，请稍后重试"
            )
        } else {
            repository.updateExportState(
                id = note.id,
                markdownStatus = result.markdownStatus,
                gitStatus = result.gitStatus,
                commitHash = result.commitHash,
                lastError = result.error
            )
        }
    }
}
