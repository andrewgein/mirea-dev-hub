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
import ru.mirea.dev.hub.contract.notification.NotificationEvent

@Configuration
class KafkaConfig {

    @Bean
    fun notificationEventsTopic(): NewTopic =
        TopicBuilder.name(NotificationEvent.TOPIC)
            .partitions(3)
            .replicas(1)
            .build()

    @Bean
    fun notificationDlt(): NewTopic =
        TopicBuilder.name("${NotificationEvent.TOPIC}.DLT")
            .partitions(3)
            .replicas(1)
            .build()

    @Bean
    fun kafkaErrorHandler(kafkaTemplate: KafkaTemplate<String, String>): DefaultErrorHandler {

        val recoverer = DeadLetterPublishingRecoverer(kafkaTemplate) { record, _ ->
            TopicPartition("${record.topic()}.DLT", record.partition())
        }

        recoverer.setFailIfSendResultIsError(true)

        return DefaultErrorHandler(recoverer, FixedBackOff(5000L, FixedBackOff.UNLIMITED_ATTEMPTS)).apply {
            addNotRetryableExceptions(JsonProcessingException::class.java, IllegalArgumentException::class.java)
        }
    }

}
