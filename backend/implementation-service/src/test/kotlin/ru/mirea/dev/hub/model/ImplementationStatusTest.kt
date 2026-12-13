package ru.mirea.dev.hub.model

import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import ru.mirea.dev.hub.contracts.ImplementationStatusChangedEvent
import java.time.Instant
import java.util.UUID

class ImplementationStatusTest {
    @Test
    fun `only documented transitions are allowed`() {
        val expected = mapOf(
            ImplementationStatus.NOT_REVIEWED to setOf(ImplementationStatus.UNDER_REVIEW),
            ImplementationStatus.UNDER_REVIEW to setOf(ImplementationStatus.CHANGES_REQUIRED, ImplementationStatus.READY_FOR_PILOT, ImplementationStatus.REJECTED),
            ImplementationStatus.CHANGES_REQUIRED to setOf(ImplementationStatus.UNDER_REVIEW),
            ImplementationStatus.READY_FOR_PILOT to setOf(ImplementationStatus.PILOT_IMPLEMENTATION, ImplementationStatus.CHANGES_REQUIRED),
            ImplementationStatus.PILOT_IMPLEMENTATION to setOf(ImplementationStatus.IMPLEMENTED, ImplementationStatus.CHANGES_REQUIRED),
            ImplementationStatus.REJECTED to setOf(ImplementationStatus.UNDER_REVIEW),
            ImplementationStatus.IMPLEMENTED to emptySet()
        )
        for (source in ImplementationStatus.entries) {
            for (target in ImplementationStatus.entries) {
                assertEquals(target in expected.getValue(source), source.canTransitionTo(target), "$source -> $target")
            }
        }
    }

    @Test
    fun `only rejection and changes required need comments`() {
        assertEquals(setOf(ImplementationStatus.REJECTED, ImplementationStatus.CHANGES_REQUIRED),
            ImplementationStatus.entries.filter { it.requiresComment() }.toSet())
    }

    @Test
    fun `shared event preserves original JSON status names and metadata`() {
        val mapper = jacksonObjectMapper().registerModule(JavaTimeModule())
        val event = ImplementationStatusChangedEvent(UUID.randomUUID(), UUID.randomUUID(),
            ImplementationStatus.UNDER_REVIEW.name, ImplementationStatus.READY_FOR_PILOT.name,
            UUID.randomUUID(), 3, Instant.parse("2026-01-01T00:00:00Z"))
        val payload = mapper.writeValueAsString(event)
        val tree = mapper.readTree(payload)
        assertEquals("UNDER_REVIEW", tree.path("previousStatus").asText())
        assertEquals("READY_FOR_PILOT", tree.path("status").asText())
        assertEquals(setOf("eventId", "projectId", "previousStatus", "status", "changedBy", "version", "occurredAt"),
            tree.fieldNames().asSequence().toSet())
        assertEquals(event, mapper.readValue<ImplementationStatusChangedEvent>(payload))
    }
}
