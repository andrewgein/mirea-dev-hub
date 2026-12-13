package ru.mirea.dev.hub.gateway.controller

import org.springframework.http.CacheControl
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.core.oidc.user.OidcUser
import org.springframework.security.web.server.csrf.CsrfToken
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.server.ServerWebExchange
import reactor.core.publisher.Mono
import ru.mirea.dev.hub.gateway.controller.dto.CsrfResponse
import ru.mirea.dev.hub.gateway.controller.dto.SessionResponse
import ru.mirea.dev.hub.gateway.service.SessionTokenService
import java.util.UUID

@RestController
@RequestMapping("/api")
class SessionController(
    private val sessionTokenService: SessionTokenService
) {

    @GetMapping("/session")
    fun getSession(
        @AuthenticationPrincipal user: OidcUser,
        exchange: ServerWebExchange
    ): Mono<ResponseEntity<SessionResponse>> {

        return sessionTokenService.getAccessToken(exchange)
            .map {
                SessionResponse(userId = UUID.fromString(user.subject), username = user.preferredUsername)
            }
            .map {
                ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(it)
            }
    }

    @GetMapping("/csrf")
    fun getCsrf(exchange: ServerWebExchange): Mono<ResponseEntity<CsrfResponse>> {
        val token = exchange.getAttribute<Mono<CsrfToken>>(CsrfToken::class.java.name)
            ?: return Mono.error(ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "CSRF token is unavailable"))

        return token.map {

            ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(
                    CsrfResponse(
                        token = it.token,
                        headerName = it.headerName,
                        parameterName = it.parameterName
                    )
                )
        }
    }

}
