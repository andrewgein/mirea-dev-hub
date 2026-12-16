package ru.mirea.dev.hub.auth.config

import org.springframework.context.annotation.Bean
import org.springframework.security.web.savedrequest.HttpSessionRequestCache
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler
import java.net.URI
import org.springframework.context.annotation.Configuration
import org.springframework.core.annotation.Order
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.security.config.Customizer
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.oauth2.core.OAuth2Error
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtValidationException
import org.springframework.security.oauth2.server.authorization.config.annotation.web.configurers.OAuth2AuthorizationServerConfigurer
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher

@Configuration
@EnableWebSecurity
class SecurityConfig(
    private val properties: AuthProperties
) {

    @Bean
    fun authorizationRequestCache() =
        HttpSessionRequestCache().apply {
            setSessionAttrName("DEVHUB_OAUTH2_SAVED_REQUEST")
            setRequestMatcher { request ->
                request.method == "GET" &&
                    request.requestURI ==
                    request.contextPath + "/oauth2/authorize"
            }
        }

    @Bean
    fun passwordEncoder(): PasswordEncoder =
        BCryptPasswordEncoder(12)

    @Bean
    @Order(1)
    fun authorizationServerSecurityFilterChain(http: HttpSecurity): SecurityFilterChain {
        val configurer = OAuth2AuthorizationServerConfigurer.authorizationServer()
        http.securityMatcher(configurer.endpointsMatcher)
            .requestCache {
                it.requestCache(authorizationRequestCache())
            }
            .with(configurer) {
                it.oidc(Customizer.withDefaults())
            }
            .authorizeHttpRequests {
                it.anyRequest().authenticated()
            }
            .exceptionHandling {
                it.defaultAuthenticationEntryPointFor(
                    LoginUrlAuthenticationEntryPoint("/login"),
                    MediaTypeRequestMatcher(MediaType.TEXT_HTML)
                )
            }
            .oauth2ResourceServer {
                it.jwt(Customizer.withDefaults())
            }

        return http.build()
    }

    @Bean
    @Order(2)
    fun apiSecurityFilterChain(http: HttpSecurity, jwtDecoder: JwtDecoder): SecurityFilterChain {
        val apiJwtDecoder = JwtDecoder { token ->
            val jwt = jwtDecoder.decode(token)
            if ("mirea-forge-api" !in jwt.audience) {
                throw JwtValidationException(
                    "Invalid token audience",
                    listOf(OAuth2Error("invalid_token"))
                )
            }
            jwt
        }
        http.securityMatcher("/api/**")
            .csrf { it.disable() }
            .sessionManagement {
                it.sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            }
            .authorizeHttpRequests {

                it.requestMatchers(
                    HttpMethod.POST,
                    "/api/auth/register"
                ).permitAll()

                it.requestMatchers(
                    "/api/auth/admin/**"
                ).hasRole("ADMIN")

                it.anyRequest().authenticated()
            }
            .oauth2ResourceServer {
                it.jwt { jwt ->
                    jwt.decoder(apiJwtDecoder)
                    jwt.jwtAuthenticationConverter(
                        jwtAuthenticationConverter()
                    )
                }
            }

        return http.build()
    }

    @Bean
    @Order(3)
    fun webSecurityFilterChain(
        http: HttpSecurity
    ): SecurityFilterChain {

        val requestCache = authorizationRequestCache()

        val successHandler =
            SavedRequestAwareAuthenticationSuccessHandler().apply {
                setRequestCache(requestCache)
                setDefaultTargetUrl(
                    URI.create(properties.gatewayRedirectUri)
                        .resolve("/oauth2/authorization/devhub")
                        .toString()
                )
            }

        http
            .requestCache {
                it.requestCache(requestCache)
            }
            .authorizeHttpRequests {

                it.requestMatchers(
                    "/login",
                    "/login-assets/**",
                    "/error",
                    "/actuator/health"
                ).permitAll()

                it.anyRequest().authenticated()
            }
            .formLogin {
                it.loginPage("/login")
                it.loginProcessingUrl("/login")
                it.successHandler(successHandler)
                it.failureUrl("/login?error")
                it.permitAll()
            }

        return http.build()
    }

    private fun jwtAuthenticationConverter():
        JwtAuthenticationConverter {

        val authoritiesConverter =
            JwtGrantedAuthoritiesConverter()

        authoritiesConverter.setAuthoritiesClaimName("roles")
        authoritiesConverter.setAuthorityPrefix("ROLE_")

        return JwtAuthenticationConverter().apply {
            setJwtGrantedAuthoritiesConverter(
                authoritiesConverter
            )
        }
    }
}
