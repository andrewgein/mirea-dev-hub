package ru.mirea.dev.hub.gateway.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity
import org.springframework.security.config.web.server.ServerHttpSecurity
import org.springframework.security.oauth2.client.oidc.web.server.logout.OidcClientInitiatedServerLogoutSuccessHandler
import org.springframework.security.oauth2.client.registration.ReactiveClientRegistrationRepository
import org.springframework.security.oauth2.client.web.server.ServerOAuth2AuthorizationRequestResolver
import org.springframework.security.oauth2.client.web.server.ServerOAuth2AuthorizedClientRepository
import org.springframework.security.web.server.SecurityWebFilterChain
import org.springframework.security.web.server.authentication.HttpStatusServerEntryPoint
import org.springframework.security.web.server.authentication.RedirectServerAuthenticationSuccessHandler
import org.springframework.security.web.server.authentication.logout.DelegatingServerLogoutHandler
import org.springframework.security.web.server.authentication.logout.SecurityContextServerLogoutHandler
import org.springframework.security.web.server.authentication.logout.ServerLogoutHandler
import ru.mirea.dev.hub.gateway.service.SessionTokenService
import org.springframework.security.web.server.authentication.logout.WebSessionServerLogoutHandler
import org.springframework.security.web.server.context.WebSessionServerSecurityContextRepository
import org.springframework.security.web.server.csrf.WebSessionServerCsrfTokenRepository
import org.springframework.security.web.server.savedrequest.NoOpServerRequestCache

@Configuration
@EnableWebFluxSecurity
class SecurityConfig(

    @Value("\${gateway.public-origin}")
    private val publicOrigin: String

) {

    @Bean
    fun securityFilterChain(
        http: ServerHttpSecurity,
        registrations: ReactiveClientRegistrationRepository,
        authorizedClientRepository: ServerOAuth2AuthorizedClientRepository,
        authorizationRequestResolver: ServerOAuth2AuthorizationRequestResolver,
        sessionTokenService: SessionTokenService
    ): SecurityWebFilterChain {
        val requestCache = NoOpServerRequestCache.getInstance()
        val securityContextRepository = WebSessionServerSecurityContextRepository()
        val authenticationSuccessHandler =
            RedirectServerAuthenticationSuccessHandler("${publicOrigin.trimEnd('/')}/").apply {
                setRequestCache(requestCache)
            }

        val logoutSuccessHandler =
            OidcClientInitiatedServerLogoutSuccessHandler(registrations).apply {
                setPostLogoutRedirectUri("${publicOrigin.trimEnd('/')}/")
            }

        val logoutHandler =
            DelegatingServerLogoutHandler(
                ServerLogoutHandler { exchange, _ -> sessionTokenService.clearSession(exchange.exchange) },
                SecurityContextServerLogoutHandler(),
                WebSessionServerLogoutHandler()
            )

        return http.securityContextRepository(securityContextRepository)
            .csrf {
                it.csrfTokenRepository(WebSessionServerCsrfTokenRepository())
            }
            .requestCache { it.requestCache(requestCache) }
            .authorizeExchange {
                it.pathMatchers(HttpMethod.GET, "/actuator/health", "/api/csrf").permitAll()
                it.pathMatchers(HttpMethod.POST, "/api/auth/register").permitAll()
                it.pathMatchers("/oauth2/authorization/devhub", "/login/oauth2/code/devhub").permitAll()
                it.pathMatchers("/api/**", "/logout").authenticated()
                it.anyExchange().denyAll()
            }
            .exceptionHandling {
                it.authenticationEntryPoint(HttpStatusServerEntryPoint(HttpStatus.UNAUTHORIZED))
            }
            .oauth2Login {
                it.authorizedClientRepository(authorizedClientRepository)
                it.authorizationRequestResolver(authorizationRequestResolver)
                it.authenticationSuccessHandler(authenticationSuccessHandler)
            }
            .logout {
                it.logoutUrl("/logout")
                it.logoutHandler(logoutHandler)
                it.logoutSuccessHandler(logoutSuccessHandler)
            }
            .build()
    }

}
