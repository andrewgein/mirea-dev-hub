package ru.mirea.dev.hub.client

import org.springframework.stereotype.Component
import ru.mirea.dev.hub.grpc.project.GetProjectLockRequest
import ru.mirea.dev.hub.grpc.project.ProjectRpcGrpc
import java.util.UUID
import java.util.concurrent.TimeUnit

@Component
class ProjectClient(private val stub: ProjectRpcGrpc.ProjectRpcBlockingStub) {
    fun isLocked(projectId: UUID): Boolean {
        val request = GetProjectLockRequest.newBuilder().setProjectId(projectId.toString()).build()
        return InternalGrpcClient.execute {
            stub.withDeadlineAfter(500, TimeUnit.MILLISECONDS).getProjectLock(request).operationId.isNotBlank()
        }
    }
}
