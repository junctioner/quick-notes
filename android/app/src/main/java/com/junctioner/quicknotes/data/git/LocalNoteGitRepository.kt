package com.junctioner.quicknotes.data.git

import android.content.Context
import com.junctioner.quicknotes.data.database.NoteEntity
import com.junctioner.quicknotes.data.markdown.NoteMarkdownWriter
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.PersonIdent
import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

class MarkdownFileWriteException(cause: Throwable) :
    Exception("Markdown 文件写入失败", cause)

data class LocalCommitResult(val commitHash: String, val createdNewCommit: Boolean)

/**
 * Private, app-owned Git repository. It has no remote in M4 and never contains
 * the Room database, credentials, or application logs.
 */
class LocalNoteGitRepository(context: Context) {
    private val repositoryDirectory = File(context.filesDir, "notes-git")
    private val mutex = Mutex()
    private val commitTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        .withZone(ZoneOffset.UTC)

    suspend fun writeAndCommit(note: NoteEntity, markdown: String): LocalCommitResult =
        mutex.withLock {
            val relativePath = NoteMarkdownWriter.relativePath(note)
            val target = File(repositoryDirectory, relativePath)
            require(target.canonicalPath.startsWith(repositoryDirectory.canonicalPath + File.separator)) {
                "记录文件路径无效"
            }

            try {
                target.parentFile?.mkdirs()
                writeAtomically(target, markdown)
            } catch (error: Exception) {
                throw MarkdownFileWriteException(error)
            }

            val git = openOrInitialize()
            git.use { repository ->
                val headBlob = repository.repository.resolve("${Constants.HEAD}:$relativePath")
                if (headBlob != null) {
                    val committedContent = repository.repository.open(headBlob).bytes
                    if (committedContent.contentEquals(markdown.toByteArray(Charsets.UTF_8))) {
                        val previousCommit = repository.log()
                            .addPath(relativePath)
                            .call()
                            .firstOrNull()
                            ?.name ?: repository.repository.resolve(Constants.HEAD).name
                        return@withLock LocalCommitResult(previousCommit, false)
                    }
                }

                repository.add().addFilepattern(relativePath).call()
                val timestamp = commitTimeFormatter.format(Instant.ofEpochMilli(note.createdAt))
                val commit = repository.commit()
                    .setMessage("Add note: $timestamp")
                    .setAuthor(PersonIdent("quick-notes", "local@quick-notes.invalid"))
                    .call()
                LocalCommitResult(commit.name, true)
            }
        }

    suspend fun pushToGitee(
        repositoryUrl: String,
        username: String,
        token: String,
        branch: String,
        pendingNotes: List<NoteEntity>
    ): GiteePushResult = mutex.withLock {
        require(repositoryUrl.isNotBlank()) { "请填写 Gitee 仓库 HTTPS 地址" }
        require(username.isNotBlank()) { "请填写 Gitee 用户名" }
        require(token.isNotBlank()) { "请配置 Gitee Token" }
        require(org.eclipse.jgit.lib.Repository.isValidRefName("refs/heads/$branch")) {
            "目标分支名称无效"
        }
        val uri = java.net.URI(repositoryUrl.trim())
        require(uri.scheme.equals("https", ignoreCase = true) &&
            uri.host.equals("gitee.com", ignoreCase = true) &&
            uri.userInfo == null && uri.query == null && uri.fragment == null
        ) { "仓库地址必须是有效的 Gitee HTTPS 地址" }
        val segments = uri.path.trim('/').split('/')
        require(segments.size == 2 && segments.none { it.isBlank() }) {
            "仓库地址格式应为 https://gitee.com/用户名/仓库名.git"
        }

        val git = Git.open(repositoryDirectory)
        git.use { repository ->
            val localRef = "refs/heads/$branch"
            if (repository.repository.resolve(localRef) == null) {
                repository.checkout()
                    .setCreateBranch(true)
                    .setName(branch)
                    .setStartPoint(Constants.HEAD)
                    .call()
            } else {
                repository.checkout().setName(branch).call()
            }

            val hasOrigin = repository.remoteList().call()
                .any { it.name == "origin" }
            if (hasOrigin) {
                repository.remoteSetUrl()
                    .setRemoteName("origin")
                    .setRemoteUri(org.eclipse.jgit.transport.URIish(repositoryUrl.trim()))
                    .call()
            } else {
                repository.remoteAdd()
                    .setName("origin")
                    .setUri(org.eclipse.jgit.transport.URIish(repositoryUrl.trim()))
                    .call()
            }

            val pushResult = repository.push()
                .setRemote("origin")
                .setCredentialsProvider(
                    org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider(username, token)
                )
                .setRefSpecs(
                    org.eclipse.jgit.transport.RefSpec("$localRef:$localRef")
                )
                .call()
                .firstOrNull()
                ?: throw IllegalStateException("Gitee 未返回 Push 结果")

            val branchUpdate = pushResult.remoteUpdates.firstOrNull {
                it.remoteName == localRef
            } ?: throw IllegalStateException("Gitee 未返回目标分支的更新状态")

            if (branchUpdate.status != org.eclipse.jgit.transport.RemoteRefUpdate.Status.OK &&
                branchUpdate.status != org.eclipse.jgit.transport.RemoteRefUpdate.Status.UP_TO_DATE
            ) {
                val message = when (branchUpdate.status) {
                    org.eclipse.jgit.transport.RemoteRefUpdate.Status.REJECTED_NONFASTFORWARD ->
                        "远程分支存在本地没有的提交，已停止 Push；请先处理分支差异"
                    org.eclipse.jgit.transport.RemoteRefUpdate.Status.REJECTED_NODELETE ->
                        "远程仓库拒绝更新，未覆盖远程内容"
                    else -> "Gitee Push 失败：${branchUpdate.status}"
                }
                throw IllegalStateException(message)
            }
            val headCommit = org.eclipse.jgit.revwalk.RevWalk(repository.repository).use { walk ->
                walk.parseCommit(repository.repository.resolve(Constants.HEAD))
            }
            val includedNoteIds = pendingNotes.filter { note ->
                org.eclipse.jgit.treewalk.TreeWalk.forPath(
                    repository.repository,
                    NoteMarkdownWriter.relativePath(note),
                    headCommit.tree
                )?.use { true } ?: false
            }.map { it.id }

            GiteePushResult(
                branch = branch,
                pushedCommit = repository.repository.resolve(Constants.HEAD).name,
                pushedAt = System.currentTimeMillis(),
                pushedNoteIds = includedNoteIds
            )
        }
    }

    private fun openOrInitialize(): Git {
        val gitDirectory = File(repositoryDirectory, ".git")
        if (gitDirectory.isDirectory) {
            return Git.open(repositoryDirectory)
        }
        repositoryDirectory.mkdirs()
        return Git.init()
            .setDirectory(repositoryDirectory)
            .setInitialBranch("main")
            .call()
    }

    private fun writeAtomically(target: File, content: String) {
        val temporary = File(target.parentFile, "${target.name}.tmp")
        temporary.writeText(content, Charsets.UTF_8)
        try {
            Files.move(
                temporary.toPath(),
                target.toPath(),
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING
            )
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(
                temporary.toPath(),
                target.toPath(),
                StandardCopyOption.REPLACE_EXISTING
            )
        }
    }
}
