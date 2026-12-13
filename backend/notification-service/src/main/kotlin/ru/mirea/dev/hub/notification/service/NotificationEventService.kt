package ru.mirea.dev.hub.service

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.mirea.dev.hub.contract.notification.NotificationEvent
import ru.mirea.dev.hub.repository.NotificationInboxRepository
import ru.mirea.dev.hub.repository.NotificationRepository

@Service
class NotificationEventService(
    private val notificationRepository: NotificationRepository,
    private val inboxRepository: NotificationInboxRepository
) {

    @Transactional
    fun process(event: NotificationEvent) {
        require(event.text.isNotBlank())
        require(event.text.length <= 2000)

        val inserted = notificationRepository.insertIfAbsent(
            id = event.eventId,
            recipientId = event.recipientId,
            text = event.text,
            occurredAt = event.occurredAt
        )

        if (inserted > 0) {
            inboxRepository.incrementRevision(event.recipientId)
        }
    }

}
