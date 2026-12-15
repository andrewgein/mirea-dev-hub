package ru.mirea.dev.hub.controller.dto

import ru.mirea.dev.hub.model.RequirementStatus
import ru.mirea.dev.hub.model.ReviewRequirement
import java.time.Instant
import java.util.UUID

data class RequirementResponse(
    val id: UUID,
    val projectId: UUID,
    val repositoryId: UUID,
    val authorId: UUID,
    val title: String,
    val description: String,
    val mandatory: Boolean,
    val status: RequirementStatus,
    val issueNumber: Long?,
    val pullRequestNumber: Long?,
    val submittedCommitSha: String?,
    val submittedBranch: String?,
    val submissionComment: String?,
    val submittedBy: UUID?,
    val decisionBy: UUID?,
    val decisionComment: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
    val version: Long
) {
    companion object {
        fun from(requirement: ReviewRequirement) =
            RequirementResponse(
                id = requirement.id,
                projectId = requirement.projectId,
                repositoryId = requirement.repositoryId,
                authorId = requirement.authorId,
                title = requirement.title,
                description = requirement.description,
                mandatory = requirement.mandatory,
                status = requirement.status,
                issueNumber = requirement.issueNumber,
                pullRequestNumber = requirement.pullRequestNumber,
                submittedCommitSha = requirement.submittedCommitSha,
                submittedBranch = requirement.submittedBranch,
                submissionComment = requirement.submissionComment,
                submittedBy = requirement.submittedBy,
                decisionBy = requirement.decisionBy,
                decisionComment = requirement.decisionComment,
                createdAt = requirement.createdAt,
                updatedAt = requirement.updatedAt,
                version = requireNotNull(requirement.version)
            )
    }

}
