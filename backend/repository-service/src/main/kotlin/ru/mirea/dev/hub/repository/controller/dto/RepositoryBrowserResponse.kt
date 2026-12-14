package ru.mirea.dev.hub.controller.dto

data class RepositoryBrowserResponse(val defaultBranch: String?, val empty: Boolean)

data class RepositoryEntryResponse(
    val name: String,
    val path: String,
    val type: String,
    val sha: String,
    val size: Long
)

data class RepositoryFileResponse(
    val entry: RepositoryEntryResponse,
    val content: String?,
    val unavailableReason: String? = null
)
