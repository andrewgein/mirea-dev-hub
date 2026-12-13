package ru.mirea.dev.hub.config

import com.fasterxml.jackson.core.JsonProcessingException
import org.apache.kafka.clients.admin.NewTopic
import org.apache.kafka.common.TopicPartition
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.kafka.config.TopicBuilder
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer
import org.springframework.kafka.listener.DefaultErrorHandler
import org.springframework.util.backoff.FixedBackOff

@Configuration
class KafkaConfig {

    @Bean
    fun projectSearchDlt(): NewTopic =
        TopicBuilder.name("project.events.v1.search.DLT")
            .partitions(3)
            .replicas(1)
            .build()

    @Bean
    fun implementationSearchDlt(): NewTopic =
        TopicBuilder.name("implementation.events.v1.search.DLT")
            .partitions(3)
            .replicas(1)
            .build()

    @Bean
    fun kafkaErrorHandler(kafkaTemplate: KafkaTemplate<String, String>): DefaultErrorHandler {

        val recoverer = DeadLetterPublishingRecoverer(kafkaTemplate) { record, _ ->
            TopicPartition("${record.topic()}.search.DLT", record.partition())
        }

        recoverer.setFailIfSendResultIsError(true)

        return DefaultErrorHandler(recoverer, FixedBackOff(3000L, FixedBackOff.UNLIMITED_ATTEMPTS)).apply {
            addNotRetryableExceptions(JsonProcessingException::class.java, IllegalArgumentException::class.java)
        }
    }
}
