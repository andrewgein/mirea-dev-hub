package ru.mirea.dev.hub.model

import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "notifications")
class Notification(
    @Id
    val id: UUID,

    @Column(nullable = false)
    val recipientId: UUID,

    @Column(nullable = false, columnDefinition = "TEXT")
    val text: String,

    @Column(nullable = false)
    val occurredAt: Instant,

    @Column(nullable = false)
    val createdAt: Instant = Instant.now(),

    @Column
    var readAt: Instant? = null,
)
