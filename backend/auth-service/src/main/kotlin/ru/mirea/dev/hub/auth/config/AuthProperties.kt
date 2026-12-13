package ru.mirea.dev.hub.auth.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "auth")
data class AuthProperties(

    val issuer: String,

    val registrationEnabled: Boolean,

    val signingKeyStore: String,
    val signingKeyStorePassword: String,

    val gatewayClientSecret: String,
    val gatewayRedirectUri: String,
    val gatewayLogoutRedirectUri: String,

    val giteaClientSecret: String,
    val giteaRedirectUri: String

)
