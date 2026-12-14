package ru.mirea.dev.hub.repository

import jakarta.persistence.LockModeType
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import ru.mirea.dev.hub.model.ProjectTransfer
import ru.mirea.dev.hub.model.TransferStatus
import java.util.UUID

interface TransferRepository : JpaRepository<ProjectTransfer, UUID> {
    fun findAllByProjectId(projectId: UUID, pageable: Pageable): Page<ProjectTransfer>

    fun findAllByProjectIdAndRequesterId(
        projectId: UUID,
        requesterId: UUID,
        pageable: Pageable
    ): Page<ProjectTransfer>

    @Query("SELECT t FROM ProjectTransfer t WHERE t.projectId = :projectId AND (t.requesterId = :actorId OR t.previousOwnerId = :actorId)")
    fun findVisibleByProjectId(
        @Param("projectId") projectId: UUID,
        @Param("actorId") actorId: UUID,
        pageable: Pageable
    ): Page<ProjectTransfer>

    fun existsByProjectIdAndStatusIn(projectId: UUID, statuses: Collection<TransferStatus>): Boolean
    fun findAllByRequesterIdOrPreviousOwnerId(
        requesterId: UUID,
        previousOwnerId: UUID,
        pageable: Pageable
    ): Page<ProjectTransfer>

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(
        """
        SELECT t FROM ProjectTransfer t
        WHERE t.id = :id
    """
    )
    fun findByIdForUpdate(@Param("id") id: UUID): ProjectTransfer?

    @Query(
        value = """
            SELECT *
            FROM project_transfers
            WHERE status = 'APPROVED'
              AND next_attempt_at <= NOW()
            ORDER BY next_attempt_at, id
            LIMIT 1
            FOR UPDATE SKIP LOCKED
        """, nativeQuery = true
    )
    fun findNextApproved(): ProjectTransfer?

}
