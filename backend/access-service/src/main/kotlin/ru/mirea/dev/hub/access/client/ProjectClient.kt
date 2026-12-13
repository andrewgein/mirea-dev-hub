package ru.mirea.dev.hub.client

import org.springframework.stereotype.Component
import ru.mirea.dev.hub.grpc.project.GetProjectRequest
import ru.mirea.dev.hub.grpc.project.GetProjectLockRequest
import ru.mirea.dev.hub.grpc.project.ProjectRpcGrpc
import ru.mirea.dev.hub.model.ProjectAccessInfo
import java.util.UUID
import java.util.concurrent.TimeUnit

@Component
class ProjectClient(
    private val stub: ProjectRpcGrpc.ProjectRpcBlockingStub
) {
    fun getProject(projectId: UUID): ProjectAccessInfo {
        val request = GetProjectRequest
            .newBuilder()
            .setProjectId(projectId.toString())
            .build()

        val response = InternalGrpcClient.execute {
            stub.withDeadlineAfter(500, TimeUnit.MILLISECONDS).getProject(request)
        }

        return ProjectAccessInfo(
            id = UUID.fromString(response.projectId),
            ownerId = UUID.fromString(response.ownerId),
            visibility = response.visibility,
            status = response.status
        )
    }

    fun getActiveOperationId(projectId: UUID): UUID? {
        val request = GetProjectLockRequest.newBuilder()
            .setProjectId(projectId.toString())
            .build()

        val response = InternalGrpcClient.execute {
            stub.withDeadlineAfter(500, TimeUnit.MILLISECONDS).getProjectLock(request)
        }

        return response.operationId.takeIf { it.isNotBlank() }?.let(UUID::fromString)
    }

    fun isLocked(projectId: UUID): Boolean = getActiveOperationId(projectId) != null
}
