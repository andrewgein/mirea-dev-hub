package ru.mirea.dev.hub.service

import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.config.GiteaProperties
import ru.mirea.dev.hub.contracts.RepositoryEvent
import ru.mirea.dev.hub.repository.GiteaAccountRepository
import ru.mirea.dev.hub.repository.GitRepositoryRepository
import ru.mirea.dev.hub.repository.WebhookDeliveryRepository
import java.security.MessageDigest
import java.util.HexFormat
import java.util.UUID
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

@Service
class WebhookService(
    private val properties: GiteaProperties,
    private val objectMapper: ObjectMapper,
    private val repository: GitRepositoryRepository,
    private val accountRepository: GiteaAccountRepository,
    private val deliveryRepository: WebhookDeliveryRepository,
    private val eventPublisher: EventPublisher
) {

    @Transactional(rollbackFor = [Exception::class])
    fun process(deliveryId: UUID, eventType: String, signature: String, body: ByteArray) {
        if (!validateSignature(signature, body)) {
            throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid webhook signature")
        }

        if (eventType !in setOf("push", "issues", "pull_request")) {
            return
        }

        val payload = objectMapper.readTree(body)
        val giteaId = payload
            .path("repository")
            .path("id")
            .asLong()
        val repo = repository.findByGiteaId(giteaId) ?: return
        if (!deliveryRepository.insertIfAbsent(deliveryId)) {
            return
        }
        val senderId = payload
            .path("sender")
            .path("id")
            .asLong()
            .takeIf { it > 0 }
        val actorId = senderId?.let {
            accountRepository.findByGiteaUserId(it)?.userId
        }
        val issue = payload.path("issue")
        val pullRequest = payload.path("pull_request")
        val number = when (eventType) {
            "issues" -> issue.path("number").asLong()
            "pull_request" -> pullRequest.path("number").asLong()
            else -> null
        }?.takeIf { it > 0 }

        eventPublisher.publish(
            RepositoryEvent(
                repositoryId = repo.id,
                projectId = repo.projectId,
                eventType = eventType,
                action = payload.path("action").asText(null),
                actorId = actorId,
                giteaActorId = senderId,
                number = number,
                ref = payload.path("ref").asText(null),
                commitSha = payload.path("after").asText(null),
                merged = if (eventType == "pull_request") {
                    pullRequest.path("merged").asBoolean()
                } else {
                    null
                },
                eventId = deliveryId
            )
        )
    }

    private fun validateSignature(signature: String, body: ByteArray): Boolean {

        val received = try {
            HexFormat.of().parseHex(signature)
        } catch (exception: IllegalArgumentException) {
            return false
        }

        val mac = Mac.getInstance("HmacSHA256")
        mac.init(
            SecretKeySpec(properties.webhookSecret.toByteArray(Charsets.UTF_8), "HmacSHA256")
        )

        val expected = mac.doFinal(body)
        return MessageDigest.isEqual(expected, received)
    }
}
