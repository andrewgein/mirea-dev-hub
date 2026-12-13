package ru.mirea.dev.hub.contracts

import java.time.Instant
import java.util.UUID

data class ImplementationStatusChangedEvent(
    val eventId: UUID,
    val projectId: UUID,
    val previousStatus: String,
    val status: String,
    val changedBy: UUID,
    val version: Long,
    val occurredAt: Instant
)
