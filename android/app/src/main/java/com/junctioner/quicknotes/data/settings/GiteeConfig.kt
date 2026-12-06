package com.junctioner.quicknotes.data.settings

data class GiteeConfig(
    val repositoryUrl: String = "",
    val username: String = "",
    val branch: String = "main",
    val tokenConfigured: Boolean = false
)

data class GiteeCredentials(
    val repositoryUrl: String,
    val username: String,
    val branch: String,
    val token: String
)
