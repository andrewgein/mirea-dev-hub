package ru.mirea.dev.hub.controller.dto

import ru.mirea.dev.hub.model.RequirementAction
import java.time.Instant
import java.util.UUID

data class RequirementActionResponse(
    val id: UUID,
    val actorId: UUID,
    val action: String,
    val comment: String?,
    val pullRequestNumber: Long?,
    val submittedCommitSha: String?,
    val submittedBranch: String?,
    val createdAt: Instant

) {
    companion object {
        fun from(action: RequirementAction) =
            RequirementActionResponse(
                id = requireNotNull(action.id),
                actorId = action.actorId,
                action = action.action,
                comment = action.comment,
                pullRequestNumber = action.pullRequestNumber,
                submittedCommitSha = action.submittedCommitSha,
                submittedBranch = action.submittedBranch,
                createdAt = action.createdAt
            )
    }
}
