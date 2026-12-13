package ru.mirea.dev.hub.client

import org.springframework.stereotype.Component
import ru.mirea.dev.hub.grpc.project.*
import ru.mirea.dev.hub.model.ProjectTransfer
import java.util.UUID
import java.util.concurrent.TimeUnit

@Component
class ProjectClient(
    private val stub: ProjectRpcGrpc.ProjectRpcBlockingStub
) {

    fun getProject(projectId: UUID): GetProjectResponse {
        val request = GetProjectRequest.newBuilder()
            .setProjectId(projectId.toString())
            .build()

        return InternalGrpcClient.execute {
            stub.withDeadlineAfter(2, TimeUnit.SECONDS).getProject(request)
        }
    }

    fun getActiveOperationId(projectId: UUID): UUID? {
        val request = GetProjectLockRequest.newBuilder()
            .setProjectId(projectId.toString())
            .build()

        val response = InternalGrpcClient.execute {
            stub.withDeadlineAfter(2, TimeUnit.SECONDS).getProjectLock(request)
        }

        return response.operationId.takeIf { it.isNotBlank() }?.let(UUID::fromString)
    }

    fun isLocked(projectId: UUID): Boolean = getActiveOperationId(projectId) != null

    fun lockProject(transfer: ProjectTransfer) {
        InternalGrpcClient.execute {
            stub.withDeadlineAfter(5, TimeUnit.SECONDS).lockProject(toLockRequest(transfer))
        }
    }

    fun unlockProject(transfer: ProjectTransfer) {
        InternalGrpcClient.execute {
            stub.withDeadlineAfter(5, TimeUnit.SECONDS).unlockProject(toLockRequest(transfer))
        }
    }

    fun changeOwner(transfer: ProjectTransfer) {

        val request = ChangeOwnerRequest.newBuilder()
            .setProjectId(transfer.projectId.toString())
            .setOperationId(transfer.id.toString())
            .setExpectedOwnerId(transfer.previousOwnerId.toString())
            .setNewOwnerId(transfer.requesterId.toString())
            .build()

        InternalGrpcClient.execute {
            stub.withDeadlineAfter(5, TimeUnit.SECONDS).changeOwner(request)
        }
    }

    private fun toLockRequest(transfer: ProjectTransfer): ProjectLockRequest =
        ProjectLockRequest.newBuilder()
            .setProjectId(transfer.projectId.toString())
            .setOperationId(transfer.id.toString())
            .build()
}
