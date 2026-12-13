package ru.mirea.dev.hub.service

import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import ru.mirea.dev.hub.contracts.ReviewEvent
import ru.mirea.dev.hub.model.ReviewAssessment
import ru.mirea.dev.hub.model.ReviewRequirement
import ru.mirea.dev.hub.shared.outbox.model.OutboxEvent
import ru.mirea.dev.hub.shared.outbox.repository.OutboxRepository
import java.util.UUID

@Service
@Transactional(propagation = Propagation.MANDATORY, rollbackFor = [Exception::class])
class EventPublisher(
    private val outboxRepository: OutboxRepository,
    private val objectMapper: ObjectMapper
) {
    fun publish(type: String, requirement: ReviewRequirement, actorId: UUID?) {
        publish(ReviewEvent(
            type = type,
            projectId = requirement.projectId,
            actorId = actorId,
            authorId = requirement.authorId,
            requirementId = requirement.id,
            repositoryId = requirement.repositoryId,
            status = requirement.status.name,
            mandatory = requirement.mandatory,
            issueNumber = requirement.issueNumber,
            pullRequestNumber = requirement.pullRequestNumber,
            version = requireNotNull(requirement.version)
        ))
    }

    fun publish(assessment: ReviewAssessment) {
        publish(ReviewEvent(
            type = "ASSESSMENT_CREATED",
            projectId = assessment.projectId,
            actorId = assessment.expertId,
            assessmentId = requireNotNull(assessment.id),
            recommendation = assessment.recommendation.name
        ))
    }

    private fun publish(event: ReviewEvent) {
        outboxRepository.save(OutboxEvent(
            id = event.eventId,
            aggregateId = event.projectId,
            topic = "review.events.v1",
            payload = objectMapper.writeValueAsString(event)
        ))
    }
}
