package ru.mirea.dev.hub.auth.controller.dto

import ru.mirea.dev.hub.auth.model.Account
import ru.mirea.dev.hub.auth.model.Role
import java.time.Instant
import java.util.UUID

data class AccountResponse(
    val id: UUID,
    val username: String,
    val email: String,
    val roles: Set<Role>,
    val enabled: Boolean,
    val createdAt: Instant

) {
    companion object {
        fun from(account: Account) = AccountResponse(
            id = requireNotNull(account.id),
            username = account.username,
            email = account.email,
            roles = account.roles.toSet(),
            enabled = account.enabled,
            createdAt = account.createdAt
        )
    }
}
