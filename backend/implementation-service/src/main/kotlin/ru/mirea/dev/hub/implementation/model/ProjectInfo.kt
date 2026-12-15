package ru.mirea.dev.hub.model

import java.util.UUID

data class ProjectInfo(
    val id: UUID,
    val ownerId: UUID,
    val visibility: String,
    val status: String
) {
    val availableForImplementation: Boolean
        get() = visibility in setOf("RESTRICTED", "UNIVERSITY") && status != "ARCHIVED"

}
