package ru.mirea.dev.hub.profile.controller.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class UpdateProfileRequest(

    @field:NotBlank
    @field:Size(max = 100)
    val firstName: String,

    @field:NotBlank
    @field:Size(max = 100)
    val lastName: String,

    @field:Size(max = 100)
    val middleName: String? = null,

    @field:Size(max = 1000)
    val bio: String? = null

)
