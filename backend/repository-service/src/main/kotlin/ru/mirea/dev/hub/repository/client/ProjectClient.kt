package ru.mirea.dev.hub.client

import org.springframework.stereotype.Component
import ru.mirea.dev.hub.grpc.project.GetProjectRequest
import ru.mirea.dev.hub.grpc.project.ProjectRpcGrpc
import java.util.UUID
import java.util.concurrent.TimeUnit

@Component
class ProjectClient(
    private val stub: ProjectRpcGrpc.ProjectRpcBlockingStub
) {
    fun getOwnerId(projectId: UUID): UUID {
        val request = GetProjectRequest
            .newBuilder()
            .setProjectId(projectId.toString())
            .build()

        val response = InternalGrpcClient.execute {
            stub.withDeadlineAfter(500, TimeUnit.MILLISECONDS).getProject(request)
        }

        return UUID.fromString(response.ownerId)
    }

}
