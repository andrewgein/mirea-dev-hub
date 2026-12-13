package ru.mirea.dev.hub.repository

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import ru.mirea.dev.hub.model.GiteaAccount
import java.util.UUID

interface GiteaAccountRepository : JpaRepository<GiteaAccount, UUID> {
    fun findByGiteaUserId(giteaUserId: Long): GiteaAccount?

    @Modifying
    @Query(
        value = """
            INSERT INTO gitea_accounts (
                user_id,
                gitea_username,
                created_at,
                next_sync_at
            )
            VALUES (:userId, :username, NOW(), NOW())
            ON CONFLICT (user_id) DO NOTHING
        """, nativeQuery = true
    )
    fun insertIfAbsent(@Param("userId") userId: UUID, @Param("username") username: String): Int

    @Query(
        value = """
            SELECT *
            FROM gitea_accounts
            WHERE gitea_user_id IS NULL
              AND next_sync_at <= NOW()
            ORDER BY next_sync_at, user_id
            LIMIT 1
            FOR UPDATE SKIP LOCKED
        """, nativeQuery = true
    )
    fun findNextPending(): GiteaAccount?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(""" SELECT a FROM GiteaAccount a WHERE a.userId = :userId """)
    fun findByIdForUpdate(@Param("userId") userId: UUID): GiteaAccount?

}
