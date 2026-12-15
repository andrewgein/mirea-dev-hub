package ru.mirea.dev.hub.model

import java.util.UUID

data class ProjectActor(
    val id: UUID,
    val roles: Set<String>
) {

    val isExpert: Boolean
        get() = "EXPERT" in roles

    val isUniversityMember: Boolean
        get() = roles.any {
            it in setOf(
                "STUDENT",
                "EXPERT",
                "ADMIN"
            )
        }

}
