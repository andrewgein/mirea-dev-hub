package ru.mirea.dev.hub.service

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.mirea.dev.hub.model.Notification
import ru.mirea.dev.hub.repository.NotificationInboxRepository
import ru.mirea.dev.hub.repository.NotificationRepository
import java.time.Instant
import java.util.UUID

@Service
class NotificationService(
    private val repository: NotificationRepository,
    private val inboxRepository: NotificationInboxRepository
) {
    @Transactional(readOnly = true)
    fun findAll(recipientId: UUID, unreadOnly: Boolean, pageable: Pageable): Page<Notification> =
        if (unreadOnly) {
            repository.findAllByRecipientIdAndReadAtIsNullOrderByCreatedAtDescIdDesc(recipientId, pageable)
        } else {
            repository.findAllByRecipientIdOrderByCreatedAtDescIdDesc(recipientId, pageable)
        }

    @Transactional(readOnly = true)
    fun countUnread(recipientId: UUID): Long = repository.countByRecipientIdAndReadAtIsNull(recipientId)

    @Transactional
    fun markAsRead(recipientId: UUID, id: UUID) {
        if (repository.markAsRead(id, recipientId, Instant.now()) > 0) {
            inboxRepository.incrementRevision(recipientId)
        }
    }

    @Transactional
    fun markAllAsRead(recipientId: UUID) {
        if (repository.markAllAsRead(recipientId, Instant.now()) > 0) {
            inboxRepository.incrementRevision(recipientId)
        }
    }
}
