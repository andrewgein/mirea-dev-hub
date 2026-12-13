package ru.mirea.dev.hub.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "gitea")
class GiteaProperties(
    val baseUrl: String,
    val publicUrl: String,
    val adminUsername: String,
    val adminToken: String,
    val webhookSecret: String
)
