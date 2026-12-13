package ru.mirea.dev.hub.contracts

import java.time.Instant
import java.util.UUID

data class TransferEvent(
    val transferId: UUID,
    val projectId: UUID,
    val previousOwnerId: UUID,
    val newOwnerId: UUID,
    val decidedBy: UUID?,
    val status: String,
    val version: Long,
    val eventId: UUID = UUID.randomUUID(),
    val occurredAt: Instant = Instant.now()
)
