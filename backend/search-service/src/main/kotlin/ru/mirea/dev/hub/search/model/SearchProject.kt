package ru.mirea.dev.hub.model

import java.time.Instant
import java.util.UUID

data class SearchProject(
    val id: UUID,
    val ownerId: UUID,
    val name: String,
    val description: String,
    val type: ProjectType,
    val status: ProjectStatus,
    val visibility: String,
    val createdAt: Instant,
    val updatedAt: Instant,
    val version: Long,
    val implementationStatus: ImplementationStatus = ImplementationStatus.NOT_REVIEWED
)
