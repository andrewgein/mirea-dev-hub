package ru.mirea.dev.hub.model

import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "git_repositories")
class GitRepository(

    @Id
    val id: UUID,

    @Column(nullable = false)
    val projectId: UUID,

    @Column(nullable = false)
    val ownerId: UUID,

    @Column(nullable = false, updatable = false)
    val ownerUsername: String,

    @Column(nullable = false, updatable = false)
    val name: String,

    @Column(unique = true)
    var giteaId: Long? = null,

    @Column(columnDefinition = "TEXT")
    var cloneUrl: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: RepositoryStatus = RepositoryStatus.PENDING,

    @Column(nullable = false)
    var nextSyncAt: Instant = Instant.now(),

    @Column(nullable = false, updatable = false)
    val createdAt: Instant = Instant.now()

)
