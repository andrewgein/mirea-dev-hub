package ru.mirea.dev.hub.controller

import org.springframework.http.CacheControl
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.*
import ru.mirea.dev.hub.service.GiteaAccountService
import java.util.UUID

@RestController
@RequestMapping("/api/repositories/credentials")
class GitCredentialsController(
    private val accountService: GiteaAccountService
) {
    @PostMapping("/rotate")
    fun rotate(@AuthenticationPrincipal jwt: Jwt): ResponseEntity<Map<String, String>> {
        val userId = UUID.fromString(jwt.subject)
        val account = accountService.findReady(userId)
        val password = accountService.rotateGitPassword(userId)

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(
                mapOf(
                    "username" to account.giteaUsername,
                    "password" to password
                )
            )
    }
}
