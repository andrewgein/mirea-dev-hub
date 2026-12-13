package ru.mirea.dev.hub.controller.dto

import ru.mirea.dev.hub.model.ProjectTransfer
import ru.mirea.dev.hub.model.TransferStatus
import ru.mirea.dev.hub.model.TransferStep
import java.time.Instant
import java.util.UUID

data class TransferResponse(
    val id: UUID,
    val projectId: UUID,
    val requesterId: UUID,
    val previousOwnerId: UUID,
    val motivation: String,
    val status: TransferStatus,
    val step: TransferStep?,
    val decidedBy: UUID?,
    val decisionComment: String?,
    val decidedAt: Instant?,
    val completedAt: Instant?,
    val totalRepositories: Long,
    val completedRepositories: Long,
    val lastError: String?,
    val createdAt: Instant,
    val updatedAt: Instant
) {
    companion object {
        fun from(transfer: ProjectTransfer) =
            TransferResponse(
                id = transfer.id,
                projectId = transfer.projectId,
                requesterId = transfer.requesterId,
                previousOwnerId = transfer.previousOwnerId,
                motivation = transfer.motivation,
                status = transfer.status,
                step = transfer.step,
                decidedBy = transfer.decidedBy,
                decisionComment = transfer.decisionComment,
                decidedAt = transfer.decidedAt,
                completedAt = transfer.completedAt,
                totalRepositories = transfer.totalRepositories,
                completedRepositories = transfer.completedRepositories,
                lastError = transfer.lastError,
                createdAt = transfer.createdAt,
                updatedAt = transfer.updatedAt
            )
    }

}
