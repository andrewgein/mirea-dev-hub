package ru.mirea.dev.hub.repository

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import ru.mirea.dev.hub.model.RequirementStatus
import ru.mirea.dev.hub.model.ReviewRequirement
import java.util.UUID

interface RequirementRepository : JpaRepository<ReviewRequirement, UUID> {

    @Query(
        value = """
            SELECT r FROM ReviewRequirement r WHERE r.projectId = :projectId
            ORDER BY CASE WHEN r.status = ru.mirea.dev.hub.model.RequirementStatus.SUBMITTED THEN 0 ELSE 1 END,
                     r.createdAt DESC, r.id DESC
        """,
        countQuery = "SELECT count(r) FROM ReviewRequirement r WHERE r.projectId = :projectId"
    )
    fun findAllByProjectIdOrderByCreatedAtDesc(
        @org.springframework.data.repository.query.Param("projectId") projectId: UUID,
        pageable: Pageable
    ): Page<ReviewRequirement>

    fun findByIdAndProjectId(id: UUID, projectId: UUID): ReviewRequirement?

    fun countByProjectIdAndMandatoryTrueAndStatusIn(projectId: UUID, statuses: Collection<RequirementStatus>): Long

    @Query(
        value = """
            SELECT *
            FROM review_requirements
            WHERE issue_number IS NULL
              AND status = 'OPEN'
              AND next_sync_at <= NOW()
            ORDER BY next_sync_at, id
            LIMIT 1
            FOR UPDATE SKIP LOCKED
        """, nativeQuery = true
    )
    fun findNextPendingIssue(): ReviewRequirement?

}
