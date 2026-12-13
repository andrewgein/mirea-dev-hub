package ru.mirea.dev.hub.controller.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import ru.mirea.dev.hub.model.ReviewRecommendation

data class CreateAssessmentRequest(
    val recommendation: ReviewRecommendation,

    @field:NotBlank
    @field:Size(max = 10000)
    val comment: String
)
