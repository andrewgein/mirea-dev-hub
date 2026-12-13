package ru.mirea.dev.hub.controller.dto

import jakarta.validation.constraints.Positive
import jakarta.validation.constraints.PositiveOrZero

data class SubmitRequirementRequest(

    @field:Positive
    val pullRequestNumber: Long,

    @field:PositiveOrZero
    val expectedVersion: Long

)
