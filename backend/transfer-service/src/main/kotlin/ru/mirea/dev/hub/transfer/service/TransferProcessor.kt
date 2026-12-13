package ru.mirea.dev.hub.service

import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.client.AccessClient
import ru.mirea.dev.hub.client.ProjectClient
import ru.mirea.dev.hub.client.RepositoryClient
import ru.mirea.dev.hub.model.*
import ru.mirea.dev.hub.repository.TransferRepository
import java.time.Instant

@Service
class TransferProcessor(
    private val repository: TransferRepository,
    private val projectClient: ProjectClient,
    private val accessClient: AccessClient,
    private val repositoryClient: RepositoryClient,
    private val eventPublisher: EventPublisher,
    private val transferNotificationService: TransferNotificationService
) {

    private val logger = LoggerFactory.getLogger(TransferProcessor::class.java)

    @Transactional(rollbackFor = [Exception::class])
    fun processNext(): Boolean {
        val transfer = repository.findNextApproved() ?: return false
        val step = requireNotNull(transfer.step)
        val nextStep = try {
            executeStep(transfer, step)
        } catch (exception: Exception) {
            if (step == TransferStep.PREPARE &&
                exception is ResponseStatusException &&
                exception.statusCode.value() == 409
            ) {

                transfer.step = TransferStep.ABORT
                transfer.lastError = "Project preparation conflict"
                transfer.attempts = 0
                transfer.nextAttemptAt = Instant.now()
                transfer.updatedAt = Instant.now()

                return true
            }

            scheduleRetry(transfer, step, exception)

            return true
        }

        transfer.attempts = 0
        transfer.updatedAt = Instant.now()

        if (step != TransferStep.ABORT) {
            transfer.lastError = null
        }

        if (nextStep == null) {
            transfer.status =
                if (step == TransferStep.ABORT) {
                    TransferStatus.FAILED
                } else {
                    transfer.completedAt = Instant.now()
                    TransferStatus.COMPLETED
                }

            transfer.step = null

            repository.flush()

            eventPublisher.publish(transfer)
            transferNotificationService.publish(transfer)
        } else {
            transfer.step = nextStep
            val delay = if (step == nextStep) 1L else 0L
            transfer.nextAttemptAt = Instant.now().plusSeconds(delay)
        }

        return true
    }

    private fun executeStep(transfer: ProjectTransfer, step: TransferStep): TransferStep? {

        return when (step) {
            TransferStep.LOCK_PROJECT -> {
                projectClient.lockProject(transfer)
                TransferStep.PREPARE
            }

            TransferStep.PREPARE -> {
                validateProject(transfer)
                repositoryClient.prepareTransfer(transfer)
                TransferStep.CHANGE_OWNER
            }

            TransferStep.CHANGE_OWNER -> {
                projectClient.changeOwner(transfer)
                TransferStep.UPDATE_ACCESS
            }

            TransferStep.UPDATE_ACCESS -> {
                accessClient.clearTransferMembers(transfer)
                TransferStep.TRANSFER_REPOSITORIES
            }

            TransferStep.TRANSFER_REPOSITORIES -> {
                val (total, completed) = repositoryClient.transferNextRepository(transfer)
                transfer.totalRepositories = total
                transfer.completedRepositories = completed

                if (completed == total) {
                    TransferStep.FINISH
                } else {
                    TransferStep.TRANSFER_REPOSITORIES
                }
            }

            TransferStep.FINISH -> {
                projectClient.unlockProject(transfer)
                null
            }

            TransferStep.ABORT -> {
                projectClient.unlockProject(transfer)
                null
            }
        }
    }

    private fun validateProject(transfer: ProjectTransfer) {
        val project = projectClient.getProject(transfer.projectId)

        if (project.ownerId !=
            transfer.previousOwnerId.toString() ||
            project.status != "SUSPENDED" ||
            project.visibility != "UNIVERSITY"
        ) {

            throw ResponseStatusException(HttpStatus.CONFLICT, "Project cannot be transferred")
        }
    }

    private fun scheduleRetry(transfer: ProjectTransfer, step: TransferStep, exception: Exception) {
        transfer.attempts += 1

        if (step != TransferStep.ABORT) {
            transfer.lastError =
                when (exception) {
                    is ResponseStatusException -> "$step: HTTP ${exception.statusCode.value()}"
                    else -> "$step: Internal operation failed"
                }
        }

        val delay = (5L * (1L shl minOf(transfer.attempts, 6))).coerceAtMost(300L)
        transfer.nextAttemptAt = Instant.now().plusSeconds(delay)

        transfer.updatedAt = Instant.now()

        logger.warn(
            "Transfer {} failed at {}, attempt {}: {}",
            transfer.id,
            step,
            transfer.attempts,
            exception.javaClass.simpleName
        )
    }
}
