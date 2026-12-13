package ru.mirea.dev.hub.model

import java.util.UUID

data class TransferActor(val id: UUID, val roles: Set<String>) {
    val isAdmin: Boolean
        get() = "ADMIN" in roles

    val isStudent: Boolean
        get() = "STUDENT" in roles
}
