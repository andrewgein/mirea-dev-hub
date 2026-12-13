package ru.mirea.dev.hub.contract.notification

import java.time.Instant
import java.util.UUID

data class NotificationEvent(
    val eventId: UUID,
    val recipientId: UUID,
    val text: String,
    val occurredAt: Instant
) {
    companion object {
        const val TOPIC = "notification.events.v2"
    }
}
