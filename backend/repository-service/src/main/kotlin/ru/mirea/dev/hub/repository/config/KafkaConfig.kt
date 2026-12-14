package ru.mirea.dev.hub.config

import org.apache.kafka.clients.admin.NewTopic
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.kafka.config.TopicBuilder
import org.springframework.kafka.listener.DefaultErrorHandler
import org.springframework.util.backoff.FixedBackOff

@Configuration
class KafkaConfig {

    @Bean
    fun repositoryEventsTopic(): NewTopic {
        return TopicBuilder
            .name("repository.events.v1")
            .partitions(3)
            .replicas(1)
            .build()
    }

    @Bean
    fun kafkaErrorHandler(): DefaultErrorHandler {
        return DefaultErrorHandler(
            FixedBackOff(2000L, 30L)
        )
    }
}
