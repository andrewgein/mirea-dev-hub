package ru.mirea.dev.hub.controller.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class CreatePullRequestRequest(

    @field:NotBlank
    @field:Size(max = 255)
    val title: String,

    @field:Size(max = 10000)
    val body: String = "",

    @field:NotBlank
    @field:Size(max = 255)
    val head: String,

    @field:NotBlank
    @field:Size(max = 255)
    val base: String = "main"

)
