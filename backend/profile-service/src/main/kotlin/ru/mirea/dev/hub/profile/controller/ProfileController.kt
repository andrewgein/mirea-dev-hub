package ru.mirea.dev.hub.profile.controller

import jakarta.validation.Valid
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.*
import ru.mirea.dev.hub.profile.controller.dto.ProfileResponse
import ru.mirea.dev.hub.profile.controller.dto.UpdateProfileRequest
import ru.mirea.dev.hub.profile.service.ProfileService
import java.util.UUID

@RestController
@RequestMapping("/api/profiles")
class ProfileController(
    private val profileService: ProfileService
) {

    @GetMapping("/me")
    fun getCurrentProfile(@AuthenticationPrincipal jwt: Jwt): ProfileResponse {
        val accountId = UUID.fromString(jwt.subject)
        return ProfileResponse.from(profileService.findById(accountId))
    }

    @GetMapping("/{id}")
    fun getProfile(@PathVariable id: UUID): ProfileResponse {
        return ProfileResponse.from(profileService.findById(id))
    }

    @GetMapping("/username/{username}")
    fun getProfileByUsername(@PathVariable username: String): ProfileResponse {
        return ProfileResponse.from(profileService.findByUsername(username))
    }

    @PutMapping("/me")
    fun updateCurrentProfile(@AuthenticationPrincipal jwt: Jwt, @Valid @RequestBody request: UpdateProfileRequest): ProfileResponse {
        val accountId = UUID.fromString(jwt.subject)

        val profile = profileService.update(
            id = accountId,
            firstName = request.firstName,
            lastName = request.lastName,
            middleName = request.middleName,
            bio = request.bio
        )

        return ProfileResponse.from(profile)
    }
}
