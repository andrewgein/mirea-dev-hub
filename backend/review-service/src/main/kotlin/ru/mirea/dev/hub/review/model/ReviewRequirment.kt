package ru.mirea.dev.hub.model

import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "review_requirements")
class ReviewRequirement(

    @Id
    val id: UUID = UUID.randomUUID(),

    @Column(nullable = false)
    val projectId: UUID,

    @Column(nullable = false)
    val repositoryId: UUID,

    @Column(nullable = false)
    val authorId: UUID,

    @Column(nullable = false, length = 255)
    val title: String,

    @Column(nullable = false, columnDefinition = "TEXT")
    val description: String,

    @Column(nullable = false)
    val mandatory: Boolean = true,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: RequirementStatus = RequirementStatus.OPEN,

    @Column
    var issueNumber: Long? = null,

    @Column
    var pullRequestNumber: Long? = null,

    @Column(length = 64)
    var submittedCommitSha: String? = null,

    @Column(length = 255)
    var submittedBranch: String? = null,

    @Column(columnDefinition = "TEXT")
    var submissionComment: String? = null,

    @Column
    var submittedBy: UUID? = null,

    @Column
    var decisionBy: UUID? = null,

    @Column
    var decisionComment: String? = null,

    @Column
    var nextSyncAt: Instant = Instant.now(),

    @Column
    val createdAt: Instant = Instant.now(),

    @Column
    var updatedAt: Instant = Instant.now(),

    @Version
    @Column(nullable = false)
    var version: Long? = null

)
