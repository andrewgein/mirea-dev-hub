package ru.mirea.dev.hub.controller.dto

import ru.mirea.dev.hub.model.GitRepository
import ru.mirea.dev.hub.model.RepositoryStatus
import java.time.Instant
import java.util.UUID

data class RepositoryResponse(
    val id: UUID,
    val projectId: UUID,
    val ownerUsername: String,
    val name: String,
    val status: RepositoryStatus,
    val cloneUrl: String?,
    val createdAt: Instant
) {
    companion object {
        fun from(repository: GitRepository) =
            RepositoryResponse(
                id = repository.id,
                projectId = repository.projectId,
                ownerUsername = repository.ownerUsername,
                name = repository.name,
                status = repository.status,
                cloneUrl = repository.cloneUrl,
                createdAt = repository.createdAt
            )
    }
}
