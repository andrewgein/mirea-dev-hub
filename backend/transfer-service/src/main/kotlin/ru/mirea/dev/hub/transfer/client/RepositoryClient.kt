package ru.mirea.dev.hub.client

import org.springframework.stereotype.Component
import ru.mirea.dev.hub.grpc.repository.*
import ru.mirea.dev.hub.model.ProjectTransfer
import java.util.concurrent.TimeUnit

@Component
class RepositoryClient(
    private val stub: RepositoryRpcGrpc.RepositoryRpcBlockingStub
) {

    fun prepareTransfer(transfer: ProjectTransfer) {
        val request = PrepareTransferRequest.newBuilder()
            .setProjectId(transfer.projectId.toString())
            .setNewOwnerId(transfer.requesterId.toString())
            .setOperationId(transfer.id.toString())
            .build()

        InternalGrpcClient.execute {
            stub.withDeadlineAfter(60, TimeUnit.SECONDS).prepareTransfer(request)
        }
    }

    fun transferNextRepository(transfer: ProjectTransfer): Pair<Long, Long> {
        val request = TransferNextRepositoryRequest.newBuilder()
            .setProjectId(transfer.projectId.toString())
            .setOperationId(transfer.id.toString())
            .setNewOwnerId(transfer.requesterId.toString())
            .build()

        val response = InternalGrpcClient.execute {
            stub.withDeadlineAfter(120, TimeUnit.SECONDS).transferNextRepository(request)
        }

        return response.total to response.completed
    }
}
