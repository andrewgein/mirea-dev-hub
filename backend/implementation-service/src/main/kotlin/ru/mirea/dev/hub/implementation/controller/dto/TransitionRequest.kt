package ru.mirea.dev.hub.controller.dto

import jakarta.validation.constraints.PositiveOrZero
import jakarta.validation.constraints.Size
import ru.mirea.dev.hub.model.ImplementationStatus

data class TransitionRequest(

    val status: ImplementationStatus,

    @field:Size(max = 2000)
    val comment: String? = null,

    @field:PositiveOrZero
    val expectedVersion: Long? = null

)
