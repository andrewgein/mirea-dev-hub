package ru.mirea.dev.hub.gateway.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.oauth2.client.ReactiveOAuth2AuthorizedClientManager
import org.springframework.security.oauth2.client.ReactiveOAuth2AuthorizedClientProviderBuilder
import org.springframework.security.oauth2.client.registration.ReactiveClientRegistrationRepository
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestCustomizers
import org.springframework.security.oauth2.client.web.DefaultReactiveOAuth2AuthorizedClientManager
import org.springframework.security.oauth2.client.web.server.DefaultServerOAuth2AuthorizationRequestResolver
import org.springframework.security.oauth2.client.web.server.ServerOAuth2AuthorizationRequestResolver
import org.springframework.security.oauth2.client.web.server.ServerOAuth2AuthorizedClientRepository
import org.springframework.security.oauth2.client.web.server.WebSessionServerOAuth2AuthorizedClientRepository

@Configuration
class OAuth2Config {

    @Bean
    fun authorizedClientRepository(): ServerOAuth2AuthorizedClientRepository {
        return WebSessionServerOAuth2AuthorizedClientRepository()
    }

    @Bean
    fun authorizationRequestResolver(registrations: ReactiveClientRegistrationRepository): ServerOAuth2AuthorizationRequestResolver {

        return DefaultServerOAuth2AuthorizationRequestResolver(registrations).apply {
            setAuthorizationRequestCustomizer(OAuth2AuthorizationRequestCustomizers.withPkce())
        }
    }

    @Bean
    fun authorizedClientManager(
        registrations: ReactiveClientRegistrationRepository,
        repository: ServerOAuth2AuthorizedClientRepository
    ): ReactiveOAuth2AuthorizedClientManager {

        val provider = ReactiveOAuth2AuthorizedClientProviderBuilder.builder()
            .refreshToken()
            .build()

        return DefaultReactiveOAuth2AuthorizedClientManager(registrations, repository).apply {
            setAuthorizedClientProvider(provider)
        }
    }

}
