package ru.mirea.dev.hub.model

import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "project_transfers")
class ProjectTransfer(

    @Column(name = "project_id", nullable = false)
    val projectId: UUID,

    @Column(name = "requester_id", nullable = false)
    val requesterId: UUID,

    @Column(name = "previous_owner_id", nullable = false)
    val previousOwnerId: UUID,

    @Column(nullable = false, columnDefinition = "TEXT")
    val motivation: String,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: TransferStatus = TransferStatus.PENDING,

    @Enumerated(EnumType.STRING)
    var step: TransferStep? = null,

    @Column(name = "decided_by")
    var decidedBy: UUID? = null,

    @Column(name = "decision_comment", columnDefinition = "TEXT")
    var decisionComment: String? = null,

    @Column(name = "decided_at")
    var decidedAt: Instant? = null,

    @Column(name = "completed_at")
    var completedAt: Instant? = null,

    @Column(name = "next_attempt_at", nullable = false)
    var nextAttemptAt: Instant = Instant.now(),

    @Column(name = "attempts", nullable = false)
    var attempts: Int = 0,

    @Column(name = "last_error", columnDefinition = "TEXT")
    var lastError: String? = null,

    @Column(name = "total_repositories", nullable = false)
    var totalRepositories: Long = 0,

    @Column(name = "completed_repositories", nullable = false)
    var completedRepositories: Long = 0,

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),

    @Version
    @Column(nullable = false)
    var version: Long? = null,

    @Id
    val id: UUID = UUID.randomUUID()

)
