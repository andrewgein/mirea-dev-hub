package ru.mirea.dev.hub.service

import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import ru.mirea.dev.hub.contracts.TransferEvent
import ru.mirea.dev.hub.model.ProjectTransfer
import ru.mirea.dev.hub.shared.outbox.model.OutboxEvent
import ru.mirea.dev.hub.shared.outbox.repository.OutboxRepository

@Service
class EventPublisher(
    private val repository: OutboxRepository,
    private val objectMapper: ObjectMapper
) {
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = [Exception::class])
    fun publish(transfer: ProjectTransfer) {
        val event = TransferEvent(
            transferId = transfer.id,
            projectId = transfer.projectId,
            previousOwnerId = transfer.previousOwnerId,
            newOwnerId = transfer.requesterId,
            decidedBy = transfer.decidedBy,
            status = transfer.status.name,
            version = requireNotNull(transfer.version)
        )
        repository.save(OutboxEvent(
            id = event.eventId,
            aggregateId = event.projectId,
            topic = "transfer.events.v1",
            payload = objectMapper.writeValueAsString(event)
        ))
    }
}
