package ru.mirea.dev.hub.model

import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "review_assessments")
class ReviewAssessment(

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null,

    @Column(nullable = false)
    val projectId: UUID,

    @Column(nullable = false)
    val expertId: UUID,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    val recommendation: ReviewRecommendation,

    @Column(nullable = false, columnDefinition = "TEXT")
    val comment: String,

    @Column(nullable = false, updatable = false)
    val createdAt: Instant = Instant.now()

)
