package ru.mirea.dev.hub.controller.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.util.UUID

data class CreateTransferRequest(

    val projectId: UUID,

    @field:NotBlank
    @field:Size(max = 5000)
    val motivation: String

)
