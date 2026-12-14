package ru.mirea.dev.hub.listener

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Component
import ru.mirea.dev.hub.contracts.ProjectEvent
import ru.mirea.dev.hub.service.RepositoryService

@Component
class ProjectEventListener(
    private val objectMapper: ObjectMapper,
    private val repositoryService: RepositoryService
) {

    @KafkaListener(topics = ["project.events.v1"])
    fun onProjectEvent(payload: String) {
        val event = objectMapper.readValue<ProjectEvent>(payload)

        if (event.type == "PROJECT_CREATED") {
            repositoryService.createDefault(event)
        }
    }

}
