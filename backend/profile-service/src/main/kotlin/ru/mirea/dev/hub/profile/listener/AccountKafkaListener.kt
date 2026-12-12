package ru.mirea.dev.hub.profile.listener

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import org.slf4j.LoggerFactory
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Component
import ru.mirea.dev.hub.contracts.AccountRegisteredEvent
import ru.mirea.dev.hub.profile.service.ProfileService

@Component
class AccountEventListener(
    private val profileService: ProfileService,
    private val objectMapper: ObjectMapper
) {

    private val logger = LoggerFactory.getLogger(AccountEventListener::class.java)

    @KafkaListener(topics = ["auth.account-registered.v1"])
    fun onAccountRegistered(payload: String) {

        val event = objectMapper.readValue<AccountRegisteredEvent>(payload)

        val created = profileService.create(
            accountId = event.accountId,
            username = event.username,
            createdAt = event.occurredAt
        )

        if (created) {
            logger.info( "Profile created for account {}", event.accountId)
        }
    }
}
