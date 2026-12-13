package ru.mirea.dev.hub.service

import org.springframework.stereotype.Service
import ru.mirea.dev.hub.client.OpenSearchClient
import ru.mirea.dev.hub.contracts.ProjectEvent
import ru.mirea.dev.hub.contracts.ImplementationStatusChangedEvent
import ru.mirea.dev.hub.model.ProjectType
import ru.mirea.dev.hub.model.ProjectStatus
import ru.mirea.dev.hub.model.ImplementationStatus

@Service
class ProjectIndexService(
    private val openSearchClient: OpenSearchClient
) {

    fun apply(event: ProjectEvent) {
        require(event.version >= 0)

        openSearchClient.upsertProject(
            projectId = event.projectId,
            data = mapOf(
                "name" to event.name,
                "description" to event.description,
                "ownerId" to event.ownerId.toString(),
                "type" to ProjectType.valueOf(event.projectType).name,
                "status" to ProjectStatus.valueOf(event.status).name,
                "visibility" to event.visibility,
                "createdAt" to event.createdAt.toString(),
                "updatedAt" to event.updatedAt.toString(),
                "version" to event.version
            )
        )
    }

    fun apply( event: ImplementationStatusChangedEvent) {
        require(event.version >= 0)

        openSearchClient.upsertImplementation(
            projectId = event.projectId,
            data = mapOf(
                "status" to ImplementationStatus.valueOf(event.status).name,
                "version" to event.version
            )
        )
    }
}
