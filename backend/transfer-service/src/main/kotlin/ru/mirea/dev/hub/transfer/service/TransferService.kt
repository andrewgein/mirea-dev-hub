package ru.mirea.dev.hub.service

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.client.ProjectClient
import ru.mirea.dev.hub.model.*
import ru.mirea.dev.hub.repository.TransferRepository
import java.time.Instant
import java.util.UUID

@Service
class TransferService(
    private val repository: TransferRepository,
    private val projectClient: ProjectClient,
    private val transferNotificationService: TransferNotificationService,
    private val eventPublisher: EventPublisher
) {

    @Transactional
    fun create(projectId: UUID, motivation: String, actor: TransferActor): ProjectTransfer {

        if (!actor.isStudent) {
            throw forbidden()
        }

        val project = projectClient.getProject(projectId)

        if (project.visibility != "UNIVERSITY") {
            throw notFound()
        }

        val ownerId = UUID.fromString(project.ownerId)

        if (ownerId == actor.id) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "You already own this project")
        }

        if (project.status != "SUSPENDED" || projectClient.isLocked(projectId)) {
            throw conflict("Project cannot be transferred")
        }

        if (repository.existsByProjectIdAndStatusIn(
                projectId, setOf(TransferStatus.PENDING, TransferStatus.APPROVED)
            )
        ) {
            throw conflict("Active transfer already exists")
        }

        val transfer = repository.saveAndFlush(
            ProjectTransfer(
                projectId = projectId,
                requesterId = actor.id,
                previousOwnerId = ownerId,
                motivation = motivation.trim()
            )
        )

        eventPublisher.publish(transfer)
        transferNotificationService.publish(transfer)
        return transfer
    }

    @Transactional(readOnly = true)
    fun findAll(
        actor: TransferActor,
        pageable: Pageable,
        projectId: UUID? = null,
        requesterOnly: Boolean = false
    ): Page<ProjectTransfer> {
        if (requesterOnly && projectId == null) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "projectId is required")
        }

        return when {
            projectId != null && requesterOnly -> repository.findAllByProjectIdAndRequesterId(projectId, actor.id, pageable)
            projectId != null && actor.isAdmin -> repository.findAllByProjectId(projectId, pageable)
            projectId != null -> repository.findVisibleByProjectId(projectId, actor.id, pageable)
            actor.isAdmin -> repository.findAll(pageable)
            else -> repository.findAllByRequesterIdOrPreviousOwnerId(actor.id, actor.id, pageable)
        }
    }

    @Transactional(readOnly = true)
    fun findById(id: UUID, actor: TransferActor): ProjectTransfer {
        val transfer = repository.findById(id).orElseThrow { notFound() }
        if (
            !actor.isAdmin &&
            actor.id != transfer.requesterId &&
            actor.id != transfer.previousOwnerId
        ) {
            throw notFound()
        }

        return transfer
    }

    @Transactional
    fun decide(id: UUID, decision: TransferDecision, comment: String?, actor: TransferActor): ProjectTransfer {

        val transfer = repository.findByIdForUpdate(id) ?: throw notFound()

        if (!actor.isAdmin &&
            actor.id != transfer.requesterId &&
            actor.id != transfer.previousOwnerId
        ) {
            throw notFound()
        }

        if (transfer.status != TransferStatus.PENDING) {
            throw conflict("Transfer is already processed")
        }

        val normalizedComment = comment?.trim()?.takeIf { it.isNotEmpty() }

        when (decision) {
            TransferDecision.APPROVE -> {
                requireOwnerOrAdmin(transfer, actor)
                val project = projectClient.getProject(transfer.projectId)
                if (project.ownerId !=
                    transfer.previousOwnerId.toString() ||
                    project.status != "SUSPENDED" ||
                    project.visibility != "UNIVERSITY" ||
                    projectClient.isLocked(transfer.projectId)
                ) {
                    throw conflict("Project cannot be transferred")
                }
                transfer.status = TransferStatus.APPROVED
                transfer.step = TransferStep.LOCK_PROJECT
                transfer.nextAttemptAt = Instant.now()
            }

            TransferDecision.REJECT -> {
                requireOwnerOrAdmin(transfer, actor)
                if (normalizedComment == null) {
                    throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Rejection reason is required")
                }

                transfer.status = TransferStatus.REJECTED
            }

            TransferDecision.CANCEL -> {

                if (transfer.requesterId != actor.id) {
                    throw forbidden()
                }

                transfer.status = TransferStatus.CANCELLED
            }
        }

        val now = Instant.now()

        transfer.decidedBy = actor.id
        transfer.decisionComment = normalizedComment
        transfer.decidedAt = now
        transfer.updatedAt = now

        repository.flush()

        eventPublisher.publish(transfer)
        transferNotificationService.publish(transfer)

        return transfer
    }

    private fun requireOwnerOrAdmin(transfer: ProjectTransfer, actor: TransferActor) {

        if (!actor.isAdmin && actor.id != transfer.previousOwnerId) {
            throw forbidden()
        }
    }

    private fun forbidden() = ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied")

    private fun notFound() = ResponseStatusException(HttpStatus.NOT_FOUND, "Project or transfer not found")

    private fun conflict(message: String) = ResponseStatusException(HttpStatus.CONFLICT, message)

}
