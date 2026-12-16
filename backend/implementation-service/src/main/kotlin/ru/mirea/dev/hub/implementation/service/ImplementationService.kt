package ru.mirea.dev.hub.service

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpStatus
import ru.mirea.dev.hub.shared.notification.NotificationEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.client.AccessClient
import ru.mirea.dev.hub.client.ProjectClient
import ru.mirea.dev.hub.model.*
import ru.mirea.dev.hub.contracts.ImplementationStatusChangedEvent
import ru.mirea.dev.hub.repository.ImplementationRepository
import ru.mirea.dev.hub.repository.ImplementationTransitionRepository
import ru.mirea.dev.hub.client.ReviewClient
import java.time.Instant
import java.util.UUID

@Service
class ImplementationService(
    private val implementationRepository: ImplementationRepository,
    private val transitionRepository: ImplementationTransitionRepository,
    private val accessClient: AccessClient,
    private val projectClient: ProjectClient,
    private val reviewClient: ReviewClient,
    private val notificationEventPublisher: NotificationEventPublisher,
    private val eventPublisher: EventPublisher
) {

    @Transactional(readOnly = true)
    fun findByProjectId(projectId: UUID): ProjectImplementation? {
        getReadPermissions(projectId)
        return implementationRepository.findById(projectId).orElse(null)
    }

    @Transactional(readOnly = true)
    fun findHistory(projectId: UUID, actor: ImplementationActor, pageable: Pageable): Page<ImplementationTransition> {

        val permissions = getReadPermissions(projectId)
        val canReview = actor.isReviewer &&
            ("ADMIN" !in actor.roles || ProjectPermission.READ_REPOSITORY in permissions)
        if (!canReview && ProjectPermission.VIEW_MEMBERS !in permissions) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Access to implementation history denied")
        }

        return transitionRepository.findAllByProjectIdOrderByImplementationVersionDesc(projectId, pageable)
    }

    @Transactional(rollbackFor = [Exception::class])
    fun transition(
        projectId: UUID,
        target: ImplementationStatus,
        comment: String?,
        expectedVersion: Long?,
        actor: ImplementationActor
    ): ProjectImplementation {

        val permissions = getReadPermissions(projectId)

        requireTransitionAccess(target, permissions, actor)

        if (projectClient.isLocked(projectId)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Project is temporarily locked")
        }
        val project = projectClient.getProject(projectId)


        if (!project.availableForImplementation) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Project is not available for implementation")
        }

        val existing = implementationRepository.findById(projectId).orElse(null)
        if (existing?.version != expectedVersion) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Implementation status has changed")
        }

        val previousStatus = existing?.status ?: ImplementationStatus.NOT_REVIEWED

        if (!previousStatus.canTransitionTo(target)) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Transition from $previousStatus to $target is not allowed"
            )
        }


        val normalizedComment = comment?.trim()?.takeIf { it.isNotEmpty() }
        if (target.requiresComment() && normalizedComment == null) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Comment is required")
        }

        if (target in setOf(
                ImplementationStatus.READY_FOR_PILOT,
                ImplementationStatus.PILOT_IMPLEMENTATION,
                ImplementationStatus.IMPLEMENTED
            )
        ) {

            val blockingRequirements = reviewClient.countBlockingRequirements(projectId)
            if (blockingRequirements > 0) {
                throw ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "There are $blockingRequirements " + "unresolved mandatory requirements"
                )
            }
        }


        val now = Instant.now()

        val implementation = existing ?: ProjectImplementation(
            projectId = projectId,
            status = target
        )

        implementation.status = target
        implementation.updatedAt = now

        val saved = implementationRepository.saveAndFlush(implementation)
        val transition = transitionRepository.saveAndFlush(
            ImplementationTransition(
                projectId = projectId,
                previousStatus = previousStatus,
                newStatus = target,
                changedBy = actor.id,
                comment = normalizedComment,
                implementationVersion =
                    requireNotNull(saved.version),
                createdAt = now
            )
        )

        eventPublisher.publish(
            ImplementationStatusChangedEvent(
                eventId = requireNotNull(transition.id),
                projectId = transition.projectId,
                previousStatus = transition.previousStatus.name,
                status = transition.newStatus.name,
                changedBy = transition.changedBy,
                version = transition.implementationVersion,
                occurredAt = transition.createdAt
            )
        )

        val recipients = accessClient.findProjectParticipants(projectId) - actor.id

        val statusName = when (target) {
            ImplementationStatus.NOT_REVIEWED -> "Не рассматривался"
            ImplementationStatus.UNDER_REVIEW -> "На рассмотрении"
            ImplementationStatus.CHANGES_REQUIRED -> "Требуется доработка"
            ImplementationStatus.READY_FOR_PILOT -> "Готов к пилотированию"
            ImplementationStatus.PILOT_IMPLEMENTATION -> "Пилотное внедрение"
            ImplementationStatus.IMPLEMENTED -> "Внедрён"
            ImplementationStatus.REJECTED -> "Не одобрен"
        }

        notificationEventPublisher.publishAll(
            recipients = recipients,
            text = "Статус внедрения проекта изменён на «$statusName»"
        )

        return saved
    }

    private fun getReadPermissions(projectId: UUID): Set<ProjectPermission> {
        val permissions = accessClient.getPermissions(projectId)
        if (ProjectPermission.READ_PROJECT !in permissions) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found")
        }

        return permissions
    }

    private fun requireTransitionAccess(
        target: ImplementationStatus,
        permissions: Set<ProjectPermission>,
        actor: ImplementationActor
    ) {

        if (actor.isReviewer) {
            return
        }

        val canSubmit = target == ImplementationStatus.UNDER_REVIEW && ProjectPermission.EDIT_PROJECT in permissions

        if (!canSubmit) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Implementation transition is not permitted")
        }
    }

}
