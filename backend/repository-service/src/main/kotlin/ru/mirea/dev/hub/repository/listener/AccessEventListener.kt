package ru.mirea.dev.hub.listener

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Component
import ru.mirea.dev.hub.contracts.AccountRegisteredEvent
import ru.mirea.dev.hub.service.GiteaAccountService

@Component
class AccountEventListener(
    private val objectMapper: ObjectMapper,
    private val accountService: GiteaAccountService
) {
    @KafkaListener(topics = ["auth.account-registered.v1"])
    fun onAccountRegistered(payload: String) {
        val event = objectMapper.readValue<AccountRegisteredEvent>(payload)
        accountService.register(userId = event.accountId, username = event.username)
    }

}
