package ru.mirea.dev.hub.listener

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Component
import ru.mirea.dev.hub.contract.notification.NotificationEvent
import ru.mirea.dev.hub.service.NotificationEventService

@Component
class NotificationEventListener(
    private val objectMapper: ObjectMapper,
    private val eventService: NotificationEventService
) {

    @KafkaListener(topics = [NotificationEvent.TOPIC])
    fun onEvent(payload: String) {
        val event = objectMapper.readValue<NotificationEvent>(payload)
        eventService.process(event)
    }

}
