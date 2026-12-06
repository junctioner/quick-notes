package com.junctioner.quicknotes.data.git

import android.content.Context
import com.junctioner.quicknotes.data.database.NoteEntity
import com.junctioner.quicknotes.data.markdown.NoteMarkdownWriter

data class NoteExportResult(
    val markdownStatus: String,
    val gitStatus: String,
    val commitHash: String?,
    val error: String? = null
)

class NoteExportService(context: Context) {
    private val localGit = LocalNoteGitRepository(context)

    suspend fun export(note: NoteEntity): NoteExportResult {
        val markdown = NoteMarkdownWriter.render(note)
        return try {
            val commit = localGit.writeAndCommit(note, markdown)
            NoteExportResult(
                markdownStatus = "GENERATED",
                gitStatus = "COMMITTED",
                commitHash = commit.commitHash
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
