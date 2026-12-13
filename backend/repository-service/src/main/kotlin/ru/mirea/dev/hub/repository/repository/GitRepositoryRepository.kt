package ru.mirea.dev.hub.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import ru.mirea.dev.hub.model.GitRepository
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.Lock
import java.util.UUID

interface GitRepositoryRepository : JpaRepository<GitRepository, UUID> {
    fun findAllByProjectIdOrderByNameAsc(projectId: UUID): List<GitRepository>
    fun findByGiteaId(giteaId: Long): GitRepository?
    fun existsByOwnerIdAndName(ownerId: UUID, name: String): Boolean
    fun existsByOwnerIdAndNameAndIdNot(ownerId: UUID, name: String, id: UUID): Boolean

    @Query(
        value = """
            SELECT *
            FROM git_repositories
            WHERE next_sync_at <= NOW()
            ORDER BY next_sync_at, id
            LIMIT 1
            FOR UPDATE SKIP LOCKED
        """, nativeQuery = true
    )
    fun findNextForSynchronization(): GitRepository?

    @Modifying
    @Query(
        """
        UPDATE GitRepository r
        SET r.nextSyncAt = CURRENT_TIMESTAMP
        WHERE r.projectId = :projectId
    """
    )
    fun scheduleSynchronization(@Param("projectId") projectId: UUID): Int


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(
        """
        SELECT r FROM GitRepository r
        WHERE r.id = :id
        """
    )
    fun findByIdForUpdate(@Param("id") id: UUID): GitRepository?

    @Query(
        value = """
        SELECT *
        FROM git_repositories
        WHERE project_id = :projectId
          AND (
              owner_id <> :newOwnerId
              OR status <> 'READY'
          )
        ORDER BY id
        LIMIT 1
        FOR UPDATE
    """, nativeQuery = true
    )
    fun findNextForTransfer(@Param("projectId") projectId: UUID, @Param("newOwnerId") newOwnerId: UUID): GitRepository?
}
