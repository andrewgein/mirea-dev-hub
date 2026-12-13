package ru.mirea.dev.hub.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import ru.mirea.dev.hub.model.NotificationInbox
import java.util.UUID

interface NotificationInboxRepository : JpaRepository<NotificationInbox, UUID> {

    @Modifying
    @Query(
        value = """
            INSERT INTO notification_inboxes (
                recipient_id,
                revision
            )
            VALUES (:recipientId, 1)
            ON CONFLICT (recipient_id)
            DO UPDATE SET revision =
                notification_inboxes.revision + 1
        """, nativeQuery = true
    )
    fun incrementRevision(@Param("recipientId") recipientId: UUID): Int

}
