package ru.mirea.dev.hub.config

import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.kafka.config.KafkaListenerEndpointRegistry
import org.springframework.stereotype.Component
import ru.mirea.dev.hub.client.OpenSearchClient

@Component
class OpenSearchInitializer(
    private val openSearchClient: OpenSearchClient,
    private val registry: KafkaListenerEndpointRegistry
) : ApplicationRunner {

    override fun run(args: ApplicationArguments) {
        openSearchClient.ensureIndexExists()
        registry.listenerContainers.forEach { it.start() }
    }
}
