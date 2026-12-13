package ru.mirea.dev.hub.model

import jakarta.persistence.*
import java.util.UUID

@Entity
@Table(name = "notification_inboxes")
class NotificationInbox(
    @Id
    @Column
    val recipientId: UUID,

    @Column(nullable = false)
    val revision: Long
)
