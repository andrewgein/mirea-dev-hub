package ru.mirea.dev.hub.service

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.model.*
import ru.mirea.dev.hub.model.event.ProjectEvent
import ru.mirea.dev.hub.model.event.ProjectEventType
import ru.mirea.dev.hub.repository.ProjectRepository
import java.time.Instant
import java.util.UUID

@Service
class ProjectService(
    private val projectRepository: ProjectRepository,
    private val eventPublisher: EventPublisher
) {

    @Transactional(readOnly = true)
    fun findAll(actor: ProjectActor, type: ProjectType?, status: ProjectStatus?, pageable: Pageable): Page<Project> {

        return projectRepository.findAllVisible(
            userId = actor.id,
            admin = actor.isAdmin,
            universityMember = actor.isUniversityMember,
            visibility = ProjectVisibility.UNIVERSITY,
            type = type,
            status = status,
            pageable = pageable
        )
    }

    @Transactional(readOnly = true)
    fun findOwned(ownerId: UUID, pageable: Pageable): Page<Project> {
        return projectRepository.findAllByOwnerId(ownerId, pageable)
    }

    @Transactional(readOnly = true)
    fun findById(id: UUID, actor: ProjectActor): Project {
        val project = getProject(id)
        if (!canRead(project, actor)) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found")
        }
        return project
    }

    @Transactional
    fun create(ownerId: UUID, name: String, description: String, type: ProjectType, visibility: ProjectVisibility): Project {
        val project = projectRepository.saveAndFlush(
            Project(
                ownerId = ownerId,
                name = name.trim(),
                description = description.trim(),
                type = type,
                visibility = visibility
            )
        )

        eventPublisher.publish(ProjectEvent.from(ProjectEventType.PROJECT_CREATED, project))
        return project
    }

    @Transactional
    fun update(id: UUID, actor: ProjectActor, name: String, description: String, type: ProjectType, status: ProjectStatus, visibility: ProjectVisibility): Project {

        val project = getProject(id)
        requireWriteAccess(project, actor)
        val previousStatus = project.status
        val normalizedName = name.trim()
        val normalizedDescription = description.trim()

        if (project.name == normalizedName &&
            project.description == normalizedDescription &&
            project.type == type &&
            project.status == status &&
            project.visibility == visibility
        ) {
            return project
        }

        project.name = normalizedName
        project.description = normalizedDescription
        project.type = type
        project.status = status
        project.visibility = visibility
        project.updatedAt = Instant.now()

        projectRepository.flush()

        val eventType = if (
            status == ProjectStatus.ARCHIVED &&
            previousStatus != ProjectStatus.ARCHIVED
        ) {
            ProjectEventType.PROJECT_ARCHIVED
        } else {
            ProjectEventType.PROJECT_UPDATED
        }

        eventPublisher.publish(ProjectEvent.from( eventType, project))

        return project
    }

    @Transactional
    fun archive(id: UUID, actor: ProjectActor): Project {

        val project = getProject(id)

        requireWriteAccess(project, actor)

        if (project.status == ProjectStatus.ARCHIVED) {
            return project
        }

        project.status = ProjectStatus.ARCHIVED
        project.updatedAt = Instant.now()

        projectRepository.flush()

        eventPublisher.publish(ProjectEvent.from(ProjectEventType.PROJECT_ARCHIVED, project))

        return project
    }

    private fun getProject(id: UUID): Project {
        return projectRepository.findById(id).orElseThrow {
            ResponseStatusException( HttpStatus.NOT_FOUND, "Project not found")
        }
    }

    private fun canRead(project: Project, actor: ProjectActor): Boolean {
        return actor.isAdmin || project.ownerId == actor.id ||
            (actor.isUniversityMember && project.visibility == ProjectVisibility.UNIVERSITY)
    }

    private fun requireWriteAccess(project: Project, actor: ProjectActor) {
        if (!canRead(project, actor)) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found") }

        if (!actor.isAdmin && project.ownerId != actor.id) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied")
        }
    }

}
