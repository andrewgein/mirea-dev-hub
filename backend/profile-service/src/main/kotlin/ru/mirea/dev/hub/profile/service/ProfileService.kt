package ru.mirea.dev.hub.profile.service

import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.profile.model.Profile
import ru.mirea.dev.hub.profile.repository.ProfileRepository
import java.time.Instant
import java.util.UUID

@Service
class ProfileService(
    private val profileRepository: ProfileRepository
) {

    @Transactional
    fun create(accountId: UUID, username: String, createdAt: Instant): Boolean {
        return profileRepository.insertIfAbsent(
            id = accountId,
            username = username,
            createdAt = createdAt
        ) > 0
    }

    @Transactional(readOnly = true)
    fun findById(id: UUID): Profile {
        return profileRepository.findById(id) .orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "Profile not found")
        }
    }

    @Transactional(readOnly = true)
    fun findByUsername(username: String): Profile {

        return profileRepository.findByUsername(username)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Profile not found")
    }

    @Transactional
    fun update(id: UUID, firstName: String, lastName: String, middleName: String?, bio: String?): Profile {

        val profile = findById(id)

        profile.firstName = firstName.trim()
        profile.lastName = lastName.trim()
        profile.middleName = middleName.normalized()
        profile.bio = bio.normalized()

        profile.updatedAt = Instant.now()

        return profile
    }

    private fun String?.normalized(): String? =
        this?.trim()?.takeIf { it.isNotEmpty() }

}
