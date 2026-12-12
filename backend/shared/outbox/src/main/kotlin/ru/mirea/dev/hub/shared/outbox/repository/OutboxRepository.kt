package ru.mirea.dev.hub.shared.outbox.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import ru.mirea.dev.hub.shared.outbox.model.OutboxEvent
import java.util.UUID

interface OutboxRepository : JpaRepository<OutboxEvent, UUID> {
    @Query(value = """
            SELECT *
            FROM outbox_events
            WHERE published_at IS NULL
            ORDER BY created_at, id
            LIMIT 1
            FOR UPDATE SKIP LOCKED
        """, nativeQuery = true)
    fun findNextUnpublished(): OutboxEvent?
}
