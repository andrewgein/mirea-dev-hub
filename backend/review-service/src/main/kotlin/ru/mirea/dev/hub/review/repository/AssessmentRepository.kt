package ru.mirea.dev.hub.repository

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import ru.mirea.dev.hub.model.ReviewAssessment
import java.util.UUID

interface AssessmentRepository : JpaRepository<ReviewAssessment, UUID> {
    fun findAllByProjectIdOrderByCreatedAtDesc(projectId: UUID, pageable: Pageable): Page<ReviewAssessment>
}
