package com.junctioner.quicknotes.data.git

data class GiteePushResult(
    val branch: String,
    val pushedCommit: String,
    val pushedAt: Long,
    val pushedNoteIds: List<String>
)
