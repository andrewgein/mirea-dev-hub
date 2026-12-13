package ru.mirea.dev.hub.client

import org.springframework.stereotype.Component
import ru.mirea.dev.hub.grpc.project.GetVisibleProjectsRequest
import ru.mirea.dev.hub.grpc.project.ProjectRpcGrpc
import ru.mirea.dev.hub.model.ProjectStatus
import ru.mirea.dev.hub.model.ProjectType
import ru.mirea.dev.hub.model.SearchProject
import java.time.Instant
import java.util.UUID
import java.util.concurrent.TimeUnit

@Component
class ProjectClient(
    private val stub: ProjectRpcGrpc.ProjectRpcBlockingStub
) {

    fun findVisible(projectIds: Collection<UUID>, token: String): List<SearchProject> {
        if (projectIds.isEmpty()) {
            return emptyList()
        }

        require(projectIds.size <= 100)

        val request = GetVisibleProjectsRequest.newBuilder()
            .addAllProjectIds(projectIds.map(UUID::toString))
            .build()

        val response = InternalGrpcClient.execute {
            InternalGrpcClient.withBearer(stub, token)
                .withDeadlineAfter(3, TimeUnit.SECONDS)
                .getVisibleProjects(request)
        }

        return response.projectsList.map {
            SearchProject(
                id = UUID.fromString(it.projectId),
                ownerId = UUID.fromString(it.ownerId),
                name = it.name,
                description = it.description,
                type = ProjectType.valueOf(it.type),
                status = ProjectStatus.valueOf(it.status),
                visibility = it.visibility,
                createdAt = Instant.parse(it.createdAt),
                updatedAt = Instant.parse(it.updatedAt),
                version = it.version
            )
        }
    }
}
