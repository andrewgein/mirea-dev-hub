package ru.mirea.dev.hub.model.event

import ru.mirea.dev.hub.model.Project
import ru.mirea.dev.hub.model.ProjectStatus
import ru.mirea.dev.hub.model.ProjectType
import ru.mirea.dev.hub.model.ProjectVisibility
import java.time.Instant
import java.util.UUID

data class ProjectEvent(
    val type: ProjectEventType,

    val projectId: UUID,
    val ownerId: UUID,

    val name: String,
    val description: String,

    val projectType: ProjectType,
    val status: ProjectStatus,
    val visibility: ProjectVisibility,

    val version: Long,

    val createdAt: Instant,
    val updatedAt: Instant,

    val eventId: UUID = UUID.randomUUID(),
    val occurredAt: Instant = Instant.now()

) {
    companion object {

        fun from(type: ProjectEventType, project: Project) = ProjectEvent(
            type = type,
            projectId = requireNotNull(project.id),
            ownerId = project.ownerId,
            name = project.name,
            description = project.description,
            projectType = project.type,
            status = project.status,
            visibility = project.visibility,
            version = requireNotNull(project.version),
            createdAt = project.createdAt,
            updatedAt = project.updatedAt
        )
    }
}
