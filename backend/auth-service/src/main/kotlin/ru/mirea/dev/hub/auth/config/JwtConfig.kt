package ru.mirea.dev.hub.auth.config

import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.RSAKey
import com.nimbusds.jose.jwk.source.ImmutableJWKSet
import com.nimbusds.jose.jwk.source.JWKSource
import com.nimbusds.jose.proc.SecurityContext
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.core.Authentication
import org.springframework.security.oauth2.core.OAuth2AuthenticationException
import org.springframework.security.oauth2.core.OAuth2Error
import org.springframework.security.oauth2.core.OAuth2ErrorCodes
import org.springframework.security.oauth2.core.oidc.OidcScopes
import org.springframework.security.oauth2.core.oidc.endpoint.OidcParameterNames
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtValidators
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenCustomizer
import ru.mirea.dev.hub.auth.repository.AccountRepository
import java.nio.file.Files
import java.nio.file.Path
import java.security.KeyStore
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey
import java.util.UUID

@Configuration
class JwtConfig(
    private val properties: AuthProperties,
    private val accountRepository: AccountRepository
) {

    @Bean
    fun rsaKey(): RSAKey {
        val keyStore = KeyStore.getInstance("PKCS12")
        val password = properties.signingKeyStorePassword.toCharArray()

        Files.newInputStream(Path.of(properties.signingKeyStore)).use {
            keyStore.load(it, password)
        }

        val privateKey = keyStore.getKey("forge", password) as RSAPrivateKey

        val publicKey = keyStore
        .getCertificate("forge")
        .publicKey as RSAPublicKey

        return RSAKey.Builder(publicKey)
        .privateKey(privateKey)
        .keyIDFromThumbprint()
        .build()
    }

    @Bean
    fun jwkSource(rsaKey: RSAKey): JWKSource<SecurityContext> = ImmutableJWKSet(JWKSet(rsaKey))

    @Bean
    fun jwtDecoder(rsaKey: RSAKey): JwtDecoder {

        val decoder = NimbusJwtDecoder
        .withPublicKey(rsaKey.toRSAPublicKey())
        .build()

        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.issuer))

        return decoder
    }

    @Bean
    fun tokenCustomizer():
    OAuth2TokenCustomizer<JwtEncodingContext> =
    OAuth2TokenCustomizer { context ->
        val principalName =
        context.authorization?.principalName
        ?: context.getPrincipal<Authentication>().name

        val accountId = UUID.fromString(principalName)

        val account = accountRepository
        .findById(accountId)
        .orElseThrow {
            OAuth2AuthenticationException(OAuth2Error(OAuth2ErrorCodes.INVALID_GRANT))
        }

        if (!account.enabled) {
            throw OAuth2AuthenticationException(OAuth2Error(OAuth2ErrorCodes.INVALID_GRANT))
        }

        context.claims.subject(accountId.toString())

        if (context.tokenType == OAuth2TokenType.ACCESS_TOKEN &&
        context.registeredClient.clientId == "forge-gateway") {

            context.claims.audience(listOf("mirea-forge-api"))
            context.claims.claim("roles", account.roles.map { it.name })
        }

        if (context.tokenType.value == OidcParameterNames.ID_TOKEN) {

            if (OidcScopes.PROFILE in context.authorizedScopes) {
                context.claims.claim("preferred_username", account.username)
            }

            if (OidcScopes.EMAIL in context.authorizedScopes) {
                context.claims.claim("email", account.email)
                context.claims.claim("email_verified", false)
            }
        }
    }
}
