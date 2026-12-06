package com.junctioner.quicknotes.data.git

import android.content.Context
import com.junctioner.quicknotes.data.database.NoteEntity
import com.junctioner.quicknotes.data.database.NoteFragmentEntity
import com.junctioner.quicknotes.data.markdown.NoteMarkdownWriter
import kotlinx.coroutines.CancellationException

data class NoteExportResult(
    val markdownStatus: String,
    val gitStatus: String,
    val commitHash: String?,
    val error: String? = null
)

class NoteExportService(context: Context) {
    private val localGit = LocalNoteGitRepository(context)

    suspend fun pushToGitee(
        repositoryUrl: String,
        username: String,
        token: String,
        branch: String,
        pendingNotes: List<NoteEntity>
    ): GiteePushResult = localGit.pushToGitee(
        repositoryUrl, username, token, branch, pendingNotes
    )

    suspend fun export(note: NoteEntity, fragments: List<NoteFragmentEntity> = emptyList()): NoteExportResult {
        val markdown = NoteMarkdownWriter.render(note, fragments)
        return try {
            val commit = localGit.writeAndCommit(note, markdown)
            NoteExportResult(
                markdownStatus = "GENERATED",
                gitStatus = "COMMITTED",
                commitHash = commit.commitHash
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: MarkdownFileWriteException) {
            NoteExportResult(
                markdownStatus = "ERROR",
                gitStatus = "ERROR",
                commitHash = null,
                error = error.cause?.message ?: error.message
            )
        } catch (error: LinkageError) {
            // Keep runtime/library incompatibilities from crashing the app or
            // the startup retry coroutine. The Room note remains authoritative.
            NoteExportResult(
                markdownStatus = "GENERATED",
                gitStatus = "ERROR",
                commitHash = null,
                error = "本地 Git 运行环境不兼容：${error.message ?: error.javaClass.simpleName}"
            )
        } catch (error: Exception) {
            NoteExportResult(
                markdownStatus = "GENERATED",
                gitStatus = "ERROR",
                commitHash = null,
                error = error.message ?: "本地 Git Commit 失败"
            )
        }
    }
}
