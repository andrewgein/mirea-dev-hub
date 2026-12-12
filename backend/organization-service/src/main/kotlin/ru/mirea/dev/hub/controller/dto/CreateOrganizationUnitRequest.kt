package ru.mirea.dev.hub.controller.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import ru.mirea.dev.hub.model.OrganizationUnitType
import java.util.UUID

data class CreateOrganizationUnitRequest(
    val type: OrganizationUnitType,

    @field:NotBlank
    @field:Size(max = 255)
    val name: String,

    @field:NotBlank
    @field:Size(max = 64)
    val code: String,

    val parentId: UUID? = null
)
