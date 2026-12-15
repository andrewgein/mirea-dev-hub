package ru.mirea.dev.hub.model

import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "requirement_actions")
class RequirementAction(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null,

    @Column(name = "requirement_id", nullable = false)
    val requirementId: UUID,

    @Column(name = "actor_id", nullable = false)
    val actorId: UUID,

    @Column(nullable = false)
    val action: String,

    @Column(columnDefinition = "TEXT")
    val comment: String? = null,

    @Column(name = "pull_request_number")
    val pullRequestNumber: Long? = null,

    @Column(length = 64)
    val submittedCommitSha: String? = null,

    @Column(length = 255)
    val submittedBranch: String? = null,

    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now()

)
