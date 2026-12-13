package ru.mirea.dev.hub.model

import jakarta.persistence.*
import java.util.UUID

@Entity
@Table(name = "project_locks")
class ProjectLock(
    @Id
    @Column
    val operationId: UUID,

    @Column(nullable = false, updatable = false)
    val projectId: UUID,

    @Column(nullable = false)
    var released: Boolean = false

)
