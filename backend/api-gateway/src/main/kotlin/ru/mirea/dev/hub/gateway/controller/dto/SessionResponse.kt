package ru.mirea.dev.hub.controller.dto

import java.util.UUID

data class SessionResponse(
    val userId: UUID,
    val username: String?
)
