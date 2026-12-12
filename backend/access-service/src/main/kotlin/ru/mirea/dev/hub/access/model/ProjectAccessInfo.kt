package ru.mirea.dev.hub.model

import java.util.UUID

data class ProjectAccessInfo(

    val id: UUID,
    val ownerId: UUID,

    val visibility: String,
    val status: String

)
