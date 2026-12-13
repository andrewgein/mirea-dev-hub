package ru.mirea.dev.hub.model

import java.util.UUID

data class SearchCandidate(
    val projectId: UUID,
    val implementationStatus: ImplementationStatus
)
