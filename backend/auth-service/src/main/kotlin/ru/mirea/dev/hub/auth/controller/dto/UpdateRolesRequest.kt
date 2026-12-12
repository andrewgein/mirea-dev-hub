package ru.mirea.dev.hub.auth.controller.dto

import jakarta.validation.constraints.NotEmpty
import ru.mirea.dev.hub.auth.model.Role

data class UpdateRolesRequest(
    @field:NotEmpty
    val roles: Set<Role>
)
