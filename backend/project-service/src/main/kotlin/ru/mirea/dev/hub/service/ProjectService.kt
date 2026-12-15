package ru.mirea.dev.hub.service

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.model.*
import ru.mirea.dev.hub.model.event.ProjectEventType
import ru.mirea.dev.hub.repository.ProjectRepository
import ru.mirea.dev.hub.client.AccessClient
import ru.mirea.dev.hub.grpc.project.ProjectSearchScope
import java.time.Instant
import java.util.UUID

@Service
class ProjectService(
    private val projectRepository: ProjectRepository,
    private val eventPublisher: EventPublisher,
    private val accessClient: AccessClient,
    private val lockService: ProjectLockService
) {


    @Transactional(readOnly = true)
    fun findAll(actor: ProjectActor, type: ProjectType?, status: ProjectStatus?, pageable: Pageable): Page<Project> {
        val memberProjectIds = if (actor.isAdmin) {
            emptyList()
        } else {
            accessClient.findMemberProjectIds()
        }

        return projectRepository.findAllVisible(
            userId = actor.id,
            admin = actor.isAdmin,
            universityMember = actor.isUniversityMember,
            visibility = ProjectVisibility.UNIVERSITY,
            expert = actor.isExpert,
            restrictedVisibility = ProjectVisibility.RESTRICTED,
            memberProjectIds = memberProjectIds,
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
    fun findPersonal(actor: ProjectActor, scope: ProjectSearchScope, pageable: Pageable): Page<Project> {
        if (scope == ProjectSearchScope.OWNED) return findOwned(actor.id, pageable)
        if (scope != ProjectSearchScope.PERSONAL && scope != ProjectSearchScope.MEMBER) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid personal project scope")
        }
        val memberProjectIds = accessClient.findMemberProjectIds()
        if (scope == ProjectSearchScope.MEMBER) {
            return if (memberProjectIds.isEmpty()) Page.empty(pageable)
            else projectRepository.findAllByIdInAndOwnerIdNot(memberProjectIds, actor.id, pageable)
        }
        if (memberProjectIds.isEmpty()) return findOwned(actor.id, pageable)
        return projectRepository.findAllVisible(
            userId = actor.id,
            admin = false,
            universityMember = false,
            visibility = ProjectVisibility.UNIVERSITY,
            expert = false,
            restrictedVisibility = ProjectVisibility.RESTRICTED,
            memberProjectIds = memberProjectIds,
            type = null,
            status = null,
            pageable = pageable
        )
    }

    @Transactional(readOnly = true)
    fun findById(id: UUID, actor: ProjectActor): Project {
        val project = getProject(id)
        requirePermission(
            accessClient.getPermissions(id),
            ProjectPermission.READ_PROJECT
        )

        return project
    }

    @Transactional(readOnly = true)
    fun findVisibleByIds(
        ids: Collection<UUID>, actor: ProjectActor, token: String,
        scope: ProjectSearchScope = ProjectSearchScope.GLOBAL
    ): List<Project> {
        require(scope != ProjectSearchScope.UNRECOGNIZED)
        if (ids.isEmpty()) return emptyList()

        val memberProjectIds = if (scope == ProjectSearchScope.OWNED ||
            (scope == ProjectSearchScope.GLOBAL && actor.isAdmin)) {
            emptySet()
        } else {
            accessClient.findMemberProjectIds(token)
        }
        return projectRepository.findAllById(ids).filter { project ->
            val owned = project.ownerId == actor.id
            val member = project.id in memberProjectIds
            when (scope) {
                ProjectSearchScope.GLOBAL -> actor.isAdmin || owned || member ||
                        (actor.isUniversityMember && project.visibility == ProjectVisibility.UNIVERSITY) ||
                        (actor.isExpert && project.visibility == ProjectVisibility.RESTRICTED)
                ProjectSearchScope.PERSONAL -> owned || member
                ProjectSearchScope.OWNED -> owned
                ProjectSearchScope.MEMBER -> member && !owned
                else -> false
            }
        }
    }

    @Transactional
    fun create(
        ownerId: UUID,
        name: String,
        description: String,
        type: ProjectType,
        visibility: ProjectVisibility
    ): Project {
        val project = projectRepository.saveAndFlush(
            Project(
                ownerId = ownerId,
                name = name.trim(),
                description = description.trim(),
                type = type,
                visibility = visibility
            )
        )

        eventPublisher.publish(ProjectEventType.PROJECT_CREATED, project)
        return project
    }

    @Transactional
    fun update(
        id: UUID,
        actor: ProjectActor,
        name: String,
        description: String,
        type: ProjectType,
        status: ProjectStatus,
        visibility: ProjectVisibility
    ): Project {

        val project = projectRepository.findByIdForUpdate(id)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found")
        val permissions = accessClient.getPermissions(id)
        requirePermission(permissions, ProjectPermission.EDIT_PROJECT)
        if (project.visibility != visibility) {
            requirePermission(permissions, ProjectPermission.CHANGE_VISIBILITY)
        }

        lockService.requireUnlocked(id)

        if (project.status != status &&
            (status == ProjectStatus.ARCHIVED || project.status == ProjectStatus.ARCHIVED)
        ) {
            requirePermission(permissions, ProjectPermission.ARCHIVE_PROJECT)
        }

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

        eventPublisher.publish(eventType, project)

        return project
    }

    @Transactional
    fun archive(id: UUID, actor: ProjectActor): Project {

        val project = projectRepository.findByIdForUpdate(id)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found")

        requirePermission(accessClient.getPermissions(id), ProjectPermission.ARCHIVE_PROJECT)

        lockService.requireUnlocked(id)

        if (project.status == ProjectStatus.ARCHIVED) {
            return project
        }

        project.status = ProjectStatus.ARCHIVED
        project.updatedAt = Instant.now()

        projectRepository.flush()

        eventPublisher.publish(ProjectEventType.PROJECT_ARCHIVED, project)

        return project
    }

    private fun getProject(id: UUID): Project {
        return projectRepository.findById(id).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found")
        }
    }

    private fun requirePermission(permissions: Set<ProjectPermission>, permission: ProjectPermission) {
        if (ProjectPermission.READ_PROJECT !in permissions) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found")
        }

        if (permission !in permissions) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied")
        }
    }

}
