package ru.mirea.dev.hub.controller.dto

import jakarta.validation.constraints.Pattern

data class CreateRepositoryRequest(
    @field:Pattern(regexp = "^[a-zA-Z0-9][a-zA-Z0-9._-]{0,63}$")
    val name: String
)
