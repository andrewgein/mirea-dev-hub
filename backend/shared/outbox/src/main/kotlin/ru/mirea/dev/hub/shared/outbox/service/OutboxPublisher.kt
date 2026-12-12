package ru.mirea.dev.hub.shared.outbox.service

import org.slf4j.LoggerFactory
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import ru.mirea.dev.hub.shared.outbox.repository.OutboxRepository
import java.time.Instant
import java.util.concurrent.TimeUnit

@Service
class OutboxPublisher(
    private val outboxRepository: OutboxRepository,
    private val kafkaTemplate: KafkaTemplate<String, String>,
    private val transactionTemplate: TransactionTemplate
) {

    private val logger = LoggerFactory.getLogger(OutboxPublisher::class.java)

    @Scheduled(fixedDelayString = "\${outbox.poll-interval-ms:1000}")
    fun publish() {
        try {
            repeat(20) {
                val published = transactionTemplate.execute {
                    val event = outboxRepository.findNextUnpublished() ?: return@execute false
                    kafkaTemplate.send(event.topic, event.aggregateId.toString(), event.payload)
                        .get(10, TimeUnit.SECONDS)
                    event.publishedAt = Instant.now()

                    true
                }

                if (published != true) {
                    return
                }
            }

        } catch (exception: Exception) {
            if (exception is InterruptedException) {
                Thread.currentThread().interrupt()
            }
            logger.error( "Failed to publish outbox event", exception)
        }
    }

}
