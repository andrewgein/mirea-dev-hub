package ru.mirea.dev.hub.contracts

import java.time.Instant
import java.util.UUID

data class AccountRegisteredEvent(
    val accountId: UUID,
    val username: String,
    val eventId: UUID,
    val occurredAt: Instant
)
