package ru.mirea.dev.hub.service

import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import ru.mirea.dev.hub.shared.outbox.model.OutboxEvent
import ru.mirea.dev.hub.contracts.ProjectEvent
import ru.mirea.dev.hub.model.Project
import ru.mirea.dev.hub.model.event.ProjectEventType
import ru.mirea.dev.hub.shared.outbox.repository.OutboxRepository

@Service
class EventPublisher(
    private val outboxRepository: OutboxRepository,
    private val objectMapper: ObjectMapper
) {
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = [Exception::class])
    fun publish(type: ProjectEventType, project: Project) {
        val event = ProjectEvent(
            type = type.name,
            projectId = requireNotNull(project.id),
            ownerId = project.ownerId,
            name = project.name,
            description = project.description,
            projectType = project.type.name,
            status = project.status.name,
            visibility = project.visibility.name,
            version = requireNotNull(project.version),
            createdAt = project.createdAt,
            updatedAt = project.updatedAt
        )
        outboxRepository.save(
            OutboxEvent(
                id = event.eventId,
                aggregateId = event.projectId,
                topic = "project.events.v1",
                payload = objectMapper.writeValueAsString(event)
            )
        )
    }
}
