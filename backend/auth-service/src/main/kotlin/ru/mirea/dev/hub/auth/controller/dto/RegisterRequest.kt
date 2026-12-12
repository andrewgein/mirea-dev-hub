package ru.mirea.dev.hub.auth.controller.dto

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class RegisterRequest(
    @field:Pattern(regexp = "^[a-zA-Z0-9][a-zA-Z0-9_-]{2,31}$")
    val username: String,

    @field:NotBlank
    @field:Email
    @field:Size(max = 254)
    val email: String,

    @field:Size(min = 12, max = 72)
    val password: String
)
