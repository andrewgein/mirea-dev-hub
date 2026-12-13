package ru.mirea.dev.hub.controller.dto

import jakarta.validation.constraints.Pattern

data class MergePullRequestRequest(
    @field:Pattern(regexp = "^(?:[a-fA-F0-9]{40}|[a-fA-F0-9]{64})$")
    val headCommitId: String

)
