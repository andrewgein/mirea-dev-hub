package ru.mirea.dev.hub.service

import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.model.Project
import ru.mirea.dev.hub.model.ProjectStatus
import ru.mirea.dev.hub.model.ProjectVisibility
import ru.mirea.dev.hub.model.event.ProjectEvent
import ru.mirea.dev.hub.model.event.ProjectEventType
import ru.mirea.dev.hub.repository.ProjectRepository
import java.time.Instant
import java.util.UUID

@Service
class ProjectOwnershipService(
    private val repository: ProjectRepository,
    private val lockService: ProjectLockService,
    private val eventPublisher: EventPublisher
) {

    @Transactional(rollbackFor = [Exception::class])
    fun changeOwner(projectId: UUID, operationId: UUID, expectedOwnerId: UUID, newOwnerId: UUID): Project {
        require(expectedOwnerId != newOwnerId)
        val project = repository.findByIdForUpdate(projectId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found")

        lockService.requireLockedBy(projectId, operationId)

        if (project.ownerId == newOwnerId) {
            return project
        }

        if (project.ownerId != expectedOwnerId) {
            throw conflict("Project owner has changed")
        }

        if (project.status != ProjectStatus.SUSPENDED || project.visibility != ProjectVisibility.UNIVERSITY) {
            throw conflict("Project cannot change ownership")
        }

        project.ownerId = newOwnerId
        project.status = ProjectStatus.IN_DEVELOPMENT
        project.updatedAt = Instant.now()

        repository.flush()

        eventPublisher.publish(ProjectEvent.from(ProjectEventType.PROJECT_UPDATED, project))
        return project
    }

    private fun conflict(message: String) =
        ResponseStatusException( HttpStatus.CONFLICT, message)
}
