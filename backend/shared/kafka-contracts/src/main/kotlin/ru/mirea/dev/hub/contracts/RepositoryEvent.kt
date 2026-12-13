package ru.mirea.dev.hub.contracts

import java.time.Instant
import java.util.UUID

data class RepositoryEvent(

    val repositoryId: UUID,
    val projectId: UUID,

    val eventType: String,
    val action: String?,

    val actorId: UUID?,
    val giteaActorId: Long?,

    val number: Long? = null,
    val ref: String? = null,
    val commitSha: String? = null,
    val merged: Boolean? = null,

    val eventId: UUID,
    val occurredAt: Instant = Instant.now()

)
