package ru.mirea.dev.hub.controller.dto

import ru.mirea.dev.hub.model.*
import java.time.Instant
import java.util.UUID

data class SearchProjectResponse(
    val id: UUID,
    val ownerId: UUID,
    val name: String,
    val description: String,
    val type: ProjectType,
    val status: ProjectStatus,
    val implementationStatus: ImplementationStatus,
    val visibility: String,
    val createdAt: Instant,
    val updatedAt: Instant
) {
    companion object {
        fun from(project: SearchProject) =
            SearchProjectResponse(
                id = project.id,
                ownerId = project.ownerId,
                name = project.name,
                description = project.description,
                type = project.type,
                status = project.status,
                implementationStatus = project.implementationStatus,
                visibility = project.visibility,
                createdAt = project.createdAt,
                updatedAt = project.updatedAt
            )
    }
}
