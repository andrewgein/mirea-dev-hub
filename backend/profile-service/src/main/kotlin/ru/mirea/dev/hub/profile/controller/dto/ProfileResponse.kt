package ru.mirea.dev.hub.profile.controller.dto

import ru.mirea.dev.hub.profile.model.Profile
import java.time.Instant
import java.util.UUID

data class ProfileResponse(

    val id: UUID,
    val username: String,

    val firstName: String?,
    val lastName: String?,
    val middleName: String?,

    val bio: String?,

    val createdAt: Instant,
    val updatedAt: Instant

) {
    companion object {
        fun from(profile: Profile) = ProfileResponse(
            id = profile.id,
            username = profile.username,
            firstName = profile.firstName,
            lastName = profile.lastName,
            middleName = profile.middleName,
            bio = profile.bio,
            createdAt = profile.createdAt,
            updatedAt = profile.updatedAt
        )
    }
}
