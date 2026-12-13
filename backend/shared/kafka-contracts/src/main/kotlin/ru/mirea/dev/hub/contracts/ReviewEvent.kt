package ru.mirea.dev.hub.contracts

import java.time.Instant
import java.util.UUID

data class ReviewEvent(
    val type: String,
    val projectId: UUID,
    val actorId: UUID?,
    val authorId: UUID? = null,
    val requirementId: UUID? = null,
    val repositoryId: UUID? = null,
    val assessmentId: UUID? = null,
    val status: String? = null,
    val recommendation: String? = null,
    val mandatory: Boolean? = null,
    val issueNumber: Long? = null,
    val pullRequestNumber: Long? = null,
    val version: Long? = null,
    val eventId: UUID = UUID.randomUUID(),
    val occurredAt: Instant = Instant.now()
)
