package ru.mirea.dev.hub.listener

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Component
import ru.mirea.dev.hub.contracts.ProjectEvent
import ru.mirea.dev.hub.contracts.ImplementationStatusChangedEvent
import ru.mirea.dev.hub.service.ProjectIndexService

@Component
class SearchEventListener(
    private val objectMapper: ObjectMapper,
    private val projectIndexService: ProjectIndexService
) {

    @KafkaListener(topics = ["project.events.v1"])
    fun onProjectEvent(payload: String) {
        val event = objectMapper.readValue<ProjectEvent>(payload)
        projectIndexService.apply(event)
    }

    @KafkaListener(topics = ["implementation.events.v1"])
    fun onImplementationEvent(payload: String) {
        val event = objectMapper.readValue<ImplementationStatusChangedEvent>(payload)
        projectIndexService.apply(event)
    }
}
