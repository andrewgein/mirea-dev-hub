package ru.mirea.dev.hub.model

import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "gitea_accounts")
class GiteaAccount(
    @Id
    @Column
    val userId: UUID,

    @Column(nullable = false, unique = true)
    val giteaUsername: String,

    @Column(unique = true)
    var giteaUserId: Long? = null,

    @Column(nullable = false)
    var nextSyncAt: Instant = Instant.now(),

    @Column(nullable = false, updatable = false)
    val createdAt: Instant = Instant.now()

)
