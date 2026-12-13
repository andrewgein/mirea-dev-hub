package ru.mirea.dev.hub.model

import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "implementation_transitions")
class ImplementationTransition(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null,

    @Column(nullable = false, updatable = false)
    val projectId: UUID,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    val previousStatus: ImplementationStatus,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    val newStatus: ImplementationStatus,

    @Column(nullable = false, updatable = false)
    val changedBy: UUID,

    @Column(columnDefinition = "TEXT", updatable = false)
    val comment: String?,

    @Column(nullable = false, updatable = false)
    val implementationVersion: Long,

    @Column(nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),

)
