package ru.mirea.dev.hub.controller.dto

import ru.mirea.dev.hub.model.Notification
import java.time.Instant
import java.util.UUID

data class NotificationResponse(
    val id: UUID,
    val text: String,
    val occurredAt: Instant,
    val createdAt: Instant,
    val readAt: Instant?
) {
    companion object {
        fun from(notification: Notification) =
            NotificationResponse(
                id = notification.id,
                text = notification.text,
                occurredAt = notification.occurredAt,
                createdAt = notification.createdAt,
                readAt = notification.readAt
            )
    }

}
