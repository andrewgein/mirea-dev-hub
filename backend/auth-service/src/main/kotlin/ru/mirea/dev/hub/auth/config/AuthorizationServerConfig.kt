package ru.mirea.dev.hub.auth.config

import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.oauth2.core.AuthorizationGrantType
import org.springframework.security.oauth2.core.ClientAuthenticationMethod
import org.springframework.security.oauth2.core.oidc.OidcScopes
import org.springframework.security.oauth2.server.authorization.JdbcOAuth2AuthorizationService
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService
import org.springframework.security.oauth2.server.authorization.client.InMemoryRegisteredClientRepository
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings
import java.time.Duration

@Configuration
class AuthorizationServerConfig(
    private val properties: AuthProperties
) {

    @Bean
    fun registeredClientRepository(passwordEncoder: PasswordEncoder): RegisteredClientRepository {
        val gateway = RegisteredClient
            .withId("forge-gateway")
            .clientId("forge-gateway")
            .clientSecret(
                passwordEncoder.encode(
                    properties.gatewayClientSecret
                )
            )
            .clientAuthenticationMethod(
                ClientAuthenticationMethod.CLIENT_SECRET_BASIC
            )
            .authorizationGrantType(
                AuthorizationGrantType.AUTHORIZATION_CODE
            )
            .authorizationGrantType(
                AuthorizationGrantType.REFRESH_TOKEN
            )
            .redirectUri(properties.gatewayRedirectUri)
            .postLogoutRedirectUri(properties.gatewayLogoutRedirectUri)
            .scope(OidcScopes.OPENID)
            .scope(OidcScopes.PROFILE)
            .scope(OidcScopes.EMAIL)
            .scope("forge")
            .clientSettings(
                ClientSettings.builder()
                    .requireProofKey(true)
                    .requireAuthorizationConsent(false)
                    .build()
            )
            .tokenSettings(tokenSettings())
            .build()

        val gitea = RegisteredClient
            .withId("gitea")
            .clientId("gitea")
            .clientSecret(
                passwordEncoder.encode(
                    properties.giteaClientSecret
                )
            )
            .clientAuthenticationMethod(
                ClientAuthenticationMethod.CLIENT_SECRET_BASIC
            )
            .clientAuthenticationMethod(
                ClientAuthenticationMethod.CLIENT_SECRET_POST
            )
            .authorizationGrantType(
                AuthorizationGrantType.AUTHORIZATION_CODE
            )
            .authorizationGrantType(
                AuthorizationGrantType.REFRESH_TOKEN
            )
            .redirectUri(properties.giteaRedirectUri)
            .scope(OidcScopes.OPENID)
            .scope(OidcScopes.PROFILE)
            .scope(OidcScopes.EMAIL)
            .clientSettings(
                ClientSettings.builder()
                    .requireAuthorizationConsent(false)
                    .build()
            )
            .tokenSettings(tokenSettings())
            .build()

        return InMemoryRegisteredClientRepository(gateway, gitea)
    }

    @Bean
    @DependsOnDatabaseInitialization
    fun authorizationService(jdbcTemplate: JdbcTemplate, registeredClientRepository: RegisteredClientRepository): OAuth2AuthorizationService =
        JdbcOAuth2AuthorizationService(
            jdbcTemplate,
            registeredClientRepository
        )

    @Bean
    fun authorizationServerSettings():
        AuthorizationServerSettings =
        AuthorizationServerSettings.builder()
            .issuer(properties.issuer)
            .build()

    private fun tokenSettings(): TokenSettings =
        TokenSettings.builder()
            .accessTokenTimeToLive(
                Duration.ofMinutes(10)
            )
            .refreshTokenTimeToLive(
                Duration.ofDays(14)
            )
            .reuseRefreshTokens(false)
            .build()
}
