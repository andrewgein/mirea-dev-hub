package ru.mirea.dev.hub.controller.dto

import ru.mirea.dev.hub.model.ImplementationStatus
import ru.mirea.dev.hub.model.ImplementationTransition
import java.time.Instant
import java.util.UUID

data class TransitionResponse(
    val id: UUID,
    val previousStatus: ImplementationStatus,
    val newStatus: ImplementationStatus,
    val changedBy: UUID,
    val comment: String?,
    val version: Long,
    val createdAt: Instant
) {

    companion object {
        fun from(transition: ImplementationTransition) = TransitionResponse(
            id = requireNotNull(transition.id),
            previousStatus = transition.previousStatus,
            newStatus = transition.newStatus,
            changedBy = transition.changedBy,
            comment = transition.comment,
            version = transition.implementationVersion,
            createdAt = transition.createdAt
        )
    }

}
