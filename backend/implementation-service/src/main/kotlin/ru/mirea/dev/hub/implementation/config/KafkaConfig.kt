package ru.mirea.dev.hub.config

import org.apache.kafka.clients.admin.NewTopic
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.kafka.config.TopicBuilder

@Configuration
class KafkaConfig {

    @Bean
    fun implementationEventsTopic(): NewTopic {
        return TopicBuilder
            .name("implementation.events.v1")
            .partitions(3)
            .replicas(1)
            .build()
    }

}
