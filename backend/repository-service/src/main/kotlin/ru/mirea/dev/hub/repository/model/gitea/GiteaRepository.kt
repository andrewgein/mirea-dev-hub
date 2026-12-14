package ru.mirea.dev.hub.model.gitea

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class GiteaRepository(
    val id: Long,
    val name: String,
    val owner: GiteaUser,
    val description: String = "",

    @JsonProperty("private")
    val privateRepository: Boolean,

    @JsonProperty("default_branch")
    val defaultBranch: String? = null,
    val empty: Boolean = false
)
