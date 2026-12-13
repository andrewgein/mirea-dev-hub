package ru.mirea.dev.hub.controller

import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import ru.mirea.dev.hub.service.WebhookService
import java.util.UUID

@RestController
@RequestMapping("/webhooks/gitea")
class WebhookController(
    private val webhookService: WebhookService
) {
    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun receive(
        @RequestHeader("X-Gitea-Delivery") deliveryId: UUID,
        @RequestHeader("X-Gitea-Event") eventType: String,
        @RequestHeader("X-Gitea-Signature") signature: String,
        @RequestBody body: ByteArray
    ) {
        webhookService.process(
            deliveryId = deliveryId,
            eventType = eventType,
            signature = signature,
            body = body
        )
    }
}
