package ru.mirea.dev.hub.mapper

import org.springframework.security.oauth2.jwt.Jwt
import ru.mirea.dev.hub.model.AccessActor
import java.util.UUID

fun Jwt.toAccessActor(): AccessActor =
    AccessActor(
        id = UUID.fromString(subject),
        roles = getClaimAsStringList("roles")?.toSet() ?: emptySet()
    )
