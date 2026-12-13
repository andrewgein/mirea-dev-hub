package ru.mirea.dev.hub.controller.dto

import ru.mirea.dev.hub.model.ImplementationStatus
import ru.mirea.dev.hub.model.ProjectImplementation
import java.time.Instant
import java.util.UUID

data class ImplementationResponse(
    val projectId: UUID,
    val status: ImplementationStatus,
    val updatedAt: Instant?,
    val version: Long?
) {
    companion object {
        fun from(projectId: UUID, implementation: ProjectImplementation?) = ImplementationResponse(
            projectId = projectId,
            status = implementation?.status ?: ImplementationStatus.NOT_REVIEWED,
            updatedAt = implementation?.updatedAt,
            version = implementation?.version
        )
    }

}
