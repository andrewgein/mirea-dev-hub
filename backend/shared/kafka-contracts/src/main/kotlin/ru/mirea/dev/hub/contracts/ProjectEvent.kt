package ru.mirea.dev.hub.contracts

import java.time.Instant
import java.util.UUID

data class ProjectEvent(
    val type: String,
    val projectId: UUID,
    val ownerId: UUID,
    val name: String,
    val description: String,
    val projectType: String,
    val status: String,
    val visibility: String,
    val version: Long,
    val createdAt: Instant,
    val updatedAt: Instant,
    val eventId: UUID = UUID.randomUUID(),
    val occurredAt: Instant = Instant.now()
)
