package ru.mirea.dev.hub.controller.dto

import ru.mirea.dev.hub.model.Project
import ru.mirea.dev.hub.model.ProjectStatus
import ru.mirea.dev.hub.model.ProjectType
import ru.mirea.dev.hub.model.ProjectVisibility
import java.time.Instant
import java.util.UUID

data class ProjectResponse(
    val id: UUID,
    val ownerId: UUID,

    val name: String,
    val description: String,

    val type: ProjectType,
    val status: ProjectStatus,
    val visibility: ProjectVisibility,

    val createdAt: Instant,
    val updatedAt: Instant,

    val version: Long
) {
    companion object {
        fun from(project: Project) = ProjectResponse(
            id = requireNotNull(project.id),
            ownerId = project.ownerId,
            name = project.name,
            description = project.description,
            type = project.type,
            status = project.status,
            visibility = project.visibility,
            createdAt = project.createdAt,
            updatedAt = project.updatedAt,
            version = requireNotNull(project.version)
        )
    }
}
