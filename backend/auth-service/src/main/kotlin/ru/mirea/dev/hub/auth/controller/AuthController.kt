package ru.mirea.dev.hub.auth.controller

import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.*
import ru.mirea.dev.hub.auth.controller.dto.AccountResponse
import ru.mirea.dev.hub.auth.controller.dto.RegisterRequest
import ru.mirea.dev.hub.auth.service.AccountService
import java.util.UUID

@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val accountService: AccountService
) {

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    fun register(@Valid @RequestBody request: RegisterRequest): AccountResponse {
        val account = accountService.register(
            username = request.username,
            email = request.email,
            password = request.password
        )
        return AccountResponse.from(account)
    }

    @GetMapping("/me")
    fun getCurrentAccount(@AuthenticationPrincipal jwt: Jwt): AccountResponse {
        val accountId = UUID.fromString(jwt.subject)
        return AccountResponse.from(
            accountService.findById(accountId)
        )
    }
}
