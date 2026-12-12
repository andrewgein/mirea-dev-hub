package ru.mirea.dev.hub.profile.config

import org.apache.kafka.clients.admin.NewTopic
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.kafka.config.TopicBuilder
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.kafka.listener.DefaultErrorHandler
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer
import org.springframework.util.backoff.FixedBackOff

@Configuration
class KafkaConfig {

    @Bean
    fun accountRegisteredDeadLetterTopic(): NewTopic =
        TopicBuilder.name("auth.account-registered.v1.DLT")
            .partitions(3)
            .replicas(1)
            .build()

    @Bean
    fun kafkaErrorHandler(kafkaTemplate: KafkaTemplate<String, String>): DefaultErrorHandler {
        val recoverer = DeadLetterPublishingRecoverer(kafkaTemplate)
        recoverer.setFailIfSendResultIsError(true)
        return DefaultErrorHandler(recoverer, FixedBackOff(3000L, 3L))
    }
}
