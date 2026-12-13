package ru.mirea.dev.hub.repository

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import ru.mirea.dev.hub.model.Notification
import java.time.Instant
import java.util.UUID

interface NotificationRepository : JpaRepository<Notification, UUID> {
    fun findAllByRecipientIdOrderByCreatedAtDescIdDesc(recipientId: UUID, pageable: Pageable): Page<Notification>
    fun findAllByRecipientIdAndReadAtIsNullOrderByCreatedAtDescIdDesc(
        recipientId: UUID,
        pageable: Pageable
    ): Page<Notification>

    fun countByRecipientIdAndReadAtIsNull(recipientId: UUID): Long


    @Modifying
    @Query(
        value = """
        INSERT INTO notifications (
            id,
            recipient_id,
            text,
            occurred_at,
            created_at
        )
        VALUES (
            :id,
            :recipientId,
            :text,
            :occurredAt,
            NOW()
        )
        ON CONFLICT (id) DO NOTHING
    """, nativeQuery = true
    )
    fun insertIfAbsent(
        @Param("id") id: UUID,
        @Param("recipientId") recipientId: UUID,
        @Param("text") text: String,
        @Param("occurredAt") occurredAt: Instant
    ): Int

    @Modifying
    @Query(
        """
        UPDATE Notification n
        SET n.readAt = :readAt
        WHERE n.id = :id
          AND n.recipientId = :recipientId
          AND n.readAt IS NULL
    """
    )
    fun markAsRead(
        @Param("id") id: UUID,
        @Param("recipientId") recipientId: UUID,
        @Param("readAt") readAt: Instant
    ): Int

    @Modifying
    @Query(
        """
        UPDATE Notification n
        SET n.readAt = :readAt
        WHERE n.recipientId = :recipientId
          AND n.readAt IS NULL
    """
    )
    fun markAllAsRead(@Param("recipientId") recipientId: UUID, @Param("readAt") readAt: Instant): Int

}
