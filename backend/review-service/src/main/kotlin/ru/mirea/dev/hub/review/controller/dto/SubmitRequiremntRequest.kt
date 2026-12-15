package ru.mirea.dev.hub.controller.dto

import jakarta.validation.constraints.Size
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.PositiveOrZero

data class SubmitRequirementRequest(

    @field:NotBlank
    @field:Size(max = 255)
    val branch: String,

    @field:Pattern(regexp = "[0-9a-f]{40}|[0-9a-f]{64}")
    val commitSha: String,

    @field:Size(max = 2000)
    val comment: String? = null,

    @field:PositiveOrZero
    val expectedVersion: Long

)
