package ru.mirea.dev.hub.model

import java.util.UUID

data class ImplementationActor(
    val id: UUID,
    val roles: Set<String>
) {
    val isReviewer: Boolean
        get() = "EXPERT" in roles || "ADMIN" in roles
}
