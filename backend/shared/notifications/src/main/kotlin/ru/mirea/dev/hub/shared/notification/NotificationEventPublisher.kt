package ru.mirea.dev.hub.shared.notification

import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import ru.mirea.dev.hub.contract.notification.NotificationEvent
import ru.mirea.dev.hub.shared.outbox.model.OutboxEvent
import ru.mirea.dev.hub.shared.outbox.repository.OutboxRepository
import java.time.Instant
import java.util.UUID

@Service
class NotificationEventPublisher(
    private val outboxRepository: OutboxRepository,
    private val objectMapper: ObjectMapper
) {

    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = [Exception::class])
    fun publish(recipientId: UUID, text: String) {
        save(recipientId, text)
    }

    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = [Exception::class])
    fun publishAll(recipients: Collection<UUID>, text: String) {
        recipients.toSet().forEach { save(it, text) }
    }

    private fun save(recipientId: UUID, text: String) {
        require(text.isNotBlank())
        require(text.length <= 2000)

        val event = NotificationEvent(
            eventId = UUID.randomUUID(),
            recipientId = recipientId,
            text = text,
            occurredAt = Instant.now()
        )

        outboxRepository.save(
            OutboxEvent(
                id = event.eventId,
                aggregateId = event.recipientId,
                topic = NotificationEvent.TOPIC,
                payload = objectMapper.writeValueAsString(event)
            )
        )
    }

}
