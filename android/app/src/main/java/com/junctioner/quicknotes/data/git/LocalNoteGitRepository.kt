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
