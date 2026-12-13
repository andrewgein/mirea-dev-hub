package ru.mirea.dev.hub.model.gitea

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class GiteaUser(
    val id: Long,
    val login: String,
    val email: String? = null,

    @JsonProperty("is_admin")
    val isAdmin: Boolean = false
)
