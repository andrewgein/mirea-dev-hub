package ru.mirea.dev.hub.model

import java.util.UUID
import ru.mirea.dev.hub.grpc.project.ProjectSearchScope

data class SearchQuery(
    val query: String?,
    val type: ProjectType?,
    val status: ProjectStatus?,
    val implementationStatus: ImplementationStatus?,
    val ownerId: UUID?,
    val sort: SearchSort,
    val offset: Int,
    val limit: Int,
    val scope: ProjectSearchScope = ProjectSearchScope.GLOBAL
)
