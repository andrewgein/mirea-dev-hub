package ru.mirea.dev.hub.auth.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.util.UUID
import ru.mirea.dev.hub.auth.model.OutboxEvent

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
