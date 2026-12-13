package ru.mirea.dev.hub.gateway.service

import org.springframework.http.HttpStatus
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.security.core.Authentication
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient
import org.springframework.security.oauth2.client.ReactiveOAuth2AuthorizedClientManager
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken
import org.springframework.security.oauth2.client.web.server.ServerOAuth2AuthorizedClientRepository
import org.springframework.security.oauth2.core.OAuth2AccessToken
import org.springframework.security.oauth2.core.OAuth2AuthorizationException
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.server.ServerWebExchange
import org.springframework.web.server.WebSession
import reactor.core.publisher.Mono
import reactor.core.publisher.Sinks
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeoutException

@Service
class SessionTokenService(
    private val authorizedClientManager: ReactiveOAuth2AuthorizedClientManager,
    private val authorizedClientRepository: ServerOAuth2AuthorizedClientRepository
) {
    // shortcut: refresh coordination is process-local; use shared credentials and distributed coordination before scaling beyond one instance.
    private val sessions = ConcurrentHashMap<String, SessionState>()

    fun getAccessToken(exchange: ServerWebExchange): Mono<OAuth2AccessToken> =
        exchange.getPrincipal<Authentication>()
            .ofType(OAuth2AuthenticationToken::class.java)
            .switchIfEmpty(Mono.error(unauthorized()))
            .flatMap { authentication ->
                exchange.session.flatMap { session ->
                    serialized(session) { state ->
                        if (state.invalidated) {
                            session.invalidate().then(Mono.error(unauthorized()))
                        } else {
                            val client = state.client?.let { Mono.just(it) }
                                ?: authorizedClientRepository.loadAuthorizedClient<OAuth2AuthorizedClient>(
                                    authentication.authorizedClientRegistrationId, authentication, exchange
                                )
                            client.switchIfEmpty(Mono.error(unauthorized()))
                                .flatMap {
                                    val request = OAuth2AuthorizeRequest.withAuthorizedClient(it)
                                        .principal(authentication)
                                        .attribute(ServerWebExchange::class.java.name, exchange)
                                        .build()
                                    authorizedClientManager.authorize(request)
                                }
                                .switchIfEmpty(Mono.error(unauthorized()))
                                .filter { it.accessToken.expiresAt?.isAfter(Instant.now()) == true }
                                .switchIfEmpty(Mono.error(unauthorized()))
                                .flatMap { latest ->
                                    state.client = latest
                                    authorizedClientRepository.saveAuthorizedClient(latest, authentication, exchange)
                                        .then(session.save())
                                        .thenReturn(latest.accessToken)
                                }
                                .timeout(Duration.ofSeconds(20))
                                .onErrorResume(OAuth2AuthorizationException::class.java) { exception ->
                                    if (exception.error.errorCode == "invalid_grant") {
                                        state.invalidated = true
                                        state.client = null
                                        session.invalidate().then(Mono.error(unauthorized()))
                                    } else {
                                        Mono.error(ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Authorization server is unavailable"))
                                    }
                                }
                                .onErrorMap(TimeoutException::class.java) {
                                    ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Authorization operation timed out")
                                }
                        }
                    }
                }
            }

    fun clearSession(exchange: ServerWebExchange): Mono<Void> = exchange.session.flatMap { session ->
        serialized(session) { state ->
            state.invalidated = true
            state.client = null
            session.invalidate()
        }
    }

    private fun <T> serialized(session: WebSession, action: (SessionState) -> Mono<T>): Mono<T> = Mono.defer {
        lateinit var previous: Mono<Void>
        val completed = Sinks.one<Void>()
        val state = requireNotNull(sessions.compute(session.id) { _, existing ->
            val current = existing ?: SessionState(session.maxIdleTime)
            synchronized(current) {
                previous = current.tail
                current.tail = completed.asMono()
                current.pending++
                current.lastUsed = Instant.now()
            }
            current
        })
        previous.then(Mono.defer { action(state) })
            .doFinally {
                synchronized(state) {
                    state.pending--
                    state.lastUsed = Instant.now()
                }
                completed.tryEmitEmpty()
            }
            // A disconnected request must not cancel an in-flight rotating refresh before its credentials are saved.
            .cache()
    }

    @Scheduled(fixedDelay = 60000)
    fun evictIdleSessions() {
        val now = Instant.now()
        sessions.keys.forEach { id ->
            sessions.computeIfPresent(id) { _, state ->
                synchronized(state) {
                    if (state.pending == 0 && state.lastUsed.plus(state.maxIdleTime).isBefore(now)) null else state
                }
            }
        }
    }

    private class SessionState(val maxIdleTime: Duration) {
        var client: OAuth2AuthorizedClient? = null
        var invalidated = false
        var tail: Mono<Void> = Mono.empty()
        var pending = 0
        var lastUsed: Instant = Instant.now()
    }

    private fun unauthorized() = ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required")
}
