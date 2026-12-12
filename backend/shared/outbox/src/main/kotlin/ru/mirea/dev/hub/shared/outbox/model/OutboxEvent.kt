package ru.mirea.dev.hub.shared.outbox.model

import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "outbox_events")
class OutboxEvent(

    @Id
    val id: UUID,

    @Column(nullable = false)
    val aggregateId: UUID,

    @Column(nullable = false)
    val topic: String,

    @Column(nullable = false, columnDefinition = "TEXT")
    val payload: String,

    @Column(nullable = false)
    val createdAt: Instant = Instant.now(),

    @Column
    var publishedAt: Instant? = null

)
