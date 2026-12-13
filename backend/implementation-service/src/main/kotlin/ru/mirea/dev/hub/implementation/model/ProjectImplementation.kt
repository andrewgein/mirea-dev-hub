package ru.mirea.dev.hub.model

import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "project_implementations")
class ProjectImplementation(

    @Id
    @Column
    val projectId: UUID,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: ImplementationStatus,

    @Column(nullable = false)
    var updatedAt: Instant = Instant.now(),

    @Version
    @Column(nullable = false)
    var version: Long? = null

)
