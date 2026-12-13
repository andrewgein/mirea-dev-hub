package ru.mirea.dev.hub.controller.dto

import jakarta.validation.constraints.Size
import ru.mirea.dev.hub.model.TransferDecision

data class TransferDecisionRequest(

    val decision: TransferDecision,

    @field:Size(max = 2000)
    val comment: String? = null

)
