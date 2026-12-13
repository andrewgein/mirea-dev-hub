package ru.mirea.dev.hub.shared.notification

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.JsonMappingException
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import org.springframework.aop.framework.ProxyFactory
import org.springframework.jdbc.datasource.DataSourceTransactionManager
import org.springframework.transaction.IllegalTransactionStateException
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource
import org.springframework.transaction.interceptor.TransactionInterceptor
import org.springframework.transaction.support.SimpleTransactionStatus
import ru.mirea.dev.hub.shared.outbox.model.OutboxEvent
import ru.mirea.dev.hub.shared.outbox.repository.OutboxRepository
import java.io.IOException
import java.util.UUID
import javax.sql.DataSource

class NotificationEventPublisherTest {
    private val repository = mock(OutboxRepository::class.java)
    private val mapper = ObjectMapper().registerModule(JavaTimeModule())
    private val publisher = NotificationEventPublisher(repository, mapper)

    @Test
    fun `fanout deduplicates recipients and emits shared contract payloads`() {
        val first = UUID.randomUUID()
        val second = UUID.randomUUID()
        publisher.publishAll(listOf(first, second, first), "New requirement")
        val rows = mockingDetails(repository).invocations.map { it.arguments[0] as OutboxEvent }
        assertEquals(2, rows.size)
        assertEquals(setOf(first, second), rows.map { it.aggregateId }.toSet())
        assertEquals(2, rows.map { it.id }.toSet().size)
        for (row in rows) {
            val payload = mapper.readTree(row.payload)
            assertEquals("notification.events.v2", row.topic)
            assertEquals(row.id.toString(), payload.path("eventId").asText())
            assertEquals(row.aggregateId.toString(), payload.path("recipientId").asText())
            assertEquals("New requirement", payload.path("text").asText())
            assertTrue(payload.hasNonNull("occurredAt"))
        }
    }

    @Test
    fun `invalid text does not enter the outbox`() {
        for (text in listOf("", " ", "x".repeat(2001))) {
            assertThrows(IllegalArgumentException::class.java) { publisher.publish(UUID.randomUUID(), text) }
        }
        verifyNoInteractions(repository)
    }

    @Test
    fun `empty recipient list does not create events`() {
        publisher.publishAll(emptySet(), "Hello")
        verifyNoInteractions(repository)
    }

    @Test
    fun `publisher requires an existing producer transaction`() {
        val transactionManager = DataSourceTransactionManager(mock(DataSource::class.java))
        val proxy = transactional(publisher, transactionManager)
        assertThrows(IllegalTransactionStateException::class.java) { proxy.publish(UUID.randomUUID(), "Hello") }
        verifyNoInteractions(repository)
    }

    @Test
    fun `serialization failure triggers transaction rollback instead of partial commit`() {
        val brokenMapper = mock(ObjectMapper::class.java)
        `when`(brokenMapper.writeValueAsString(any())).thenThrow(JsonMappingException.fromUnexpectedIOE(IOException("serialization failed")))
        val manager = mock(PlatformTransactionManager::class.java)
        val status = SimpleTransactionStatus()
        `when`(manager.getTransaction(any(TransactionDefinition::class.java))).thenReturn(status)
        val proxy = transactional(NotificationEventPublisher(repository, brokenMapper), manager)
        assertThrows(JsonMappingException::class.java) { proxy.publish(UUID.randomUUID(), "Hello") }
        verify(manager).rollback(status)
        verify(manager, never()).commit(status)
        verifyNoInteractions(repository)
    }

    private fun transactional(target: NotificationEventPublisher, manager: PlatformTransactionManager): NotificationEventPublisher =
        ProxyFactory(target).apply {
            addAdvice(TransactionInterceptor(manager, AnnotationTransactionAttributeSource()))
        }.proxy as NotificationEventPublisher
}
