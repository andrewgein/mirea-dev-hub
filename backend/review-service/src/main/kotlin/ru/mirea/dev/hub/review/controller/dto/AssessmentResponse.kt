package ru.mirea.dev.hub.controller.dto

import ru.mirea.dev.hub.model.ReviewAssessment
import ru.mirea.dev.hub.model.ReviewRecommendation
import java.time.Instant
import java.util.UUID

data class AssessmentResponse(
    val id: UUID,
    val projectId: UUID,
    val expertId: UUID,
    val recommendation: ReviewRecommendation,
    val comment: String,
    val createdAt: Instant
) {
    companion object {
        fun from(assessment: ReviewAssessment) =
            AssessmentResponse(
                id = requireNotNull(assessment.id),
                projectId = assessment.projectId,
                expertId = assessment.expertId,
                recommendation = assessment.recommendation,
                comment = assessment.comment,
                createdAt = assessment.createdAt
            )
    }
}
