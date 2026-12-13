package ru.mirea.dev.hub.service

import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import ru.mirea.dev.hub.shared.outbox.model.OutboxEvent
import ru.mirea.dev.hub.contracts.ImplementationStatusChangedEvent
import ru.mirea.dev.hub.shared.outbox.repository.OutboxRepository

@Service
class EventPublisher(
    private val outboxRepository: OutboxRepository,
    private val objectMapper: ObjectMapper
) {

    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = [Exception::class])
    fun publish(event: ImplementationStatusChangedEvent) {
        outboxRepository.save(
            OutboxEvent(
                id = event.eventId,
                aggregateId = event.projectId,
                topic = "implementation.events.v1",
                payload = objectMapper.writeValueAsString(event)
            )
        )
    }

}
