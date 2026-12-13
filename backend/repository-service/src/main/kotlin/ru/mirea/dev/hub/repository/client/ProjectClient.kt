package ru.mirea.dev.hub.client

import org.springframework.stereotype.Component
import ru.mirea.dev.hub.grpc.project.GetProjectRequest
import ru.mirea.dev.hub.grpc.project.GetProjectResponse
import ru.mirea.dev.hub.grpc.project.GetProjectLockRequest
import ru.mirea.dev.hub.grpc.project.ProjectRpcGrpc
import java.util.UUID
import java.util.concurrent.TimeUnit

@Component
class ProjectClient(
    private val stub: ProjectRpcGrpc.ProjectRpcBlockingStub
) {
    fun getOwnerId(projectId: UUID): UUID = UUID.fromString(getProject(projectId).ownerId)

    fun getProject(projectId: UUID): GetProjectResponse {
        val request = GetProjectRequest.newBuilder()
            .setProjectId(projectId.toString())
            .build()

        return InternalGrpcClient.execute {
            stub.withDeadlineAfter(500, TimeUnit.MILLISECONDS).getProject(request)
        }
    }

    fun getActiveOperationId(projectId: UUID): UUID? {
        val request = GetProjectLockRequest.newBuilder().setProjectId(projectId.toString()).build()
        val response = InternalGrpcClient.execute {
            stub.withDeadlineAfter(500, TimeUnit.MILLISECONDS).getProjectLock(request)
        }
        return response.operationId.takeIf { it.isNotBlank() }?.let(UUID::fromString)
    }

    fun isLocked(projectId: UUID): Boolean = getActiveOperationId(projectId) != null

}
