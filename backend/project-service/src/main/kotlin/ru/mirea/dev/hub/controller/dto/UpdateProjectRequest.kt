package ru.mirea.dev.hub.controller.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import ru.mirea.dev.hub.model.ProjectStatus
import ru.mirea.dev.hub.model.ProjectType
import ru.mirea.dev.hub.model.ProjectVisibility

data class UpdateProjectRequest(

    @field:NotBlank
    @field:Size(max = 255)
    val name: String,

    @field:Size(max = 10000)
    val description: String,

    val type: ProjectType,

    val status: ProjectStatus,

    val visibility: ProjectVisibility

)
