package ru.mirea.dev.hub.client

import org.springframework.stereotype.Component
import ru.mirea.dev.hub.grpc.access.*
import ru.mirea.dev.hub.model.ProjectTransfer
import java.util.concurrent.TimeUnit

@Component
class AccessClient(
    private val stub: AccessRpcGrpc.AccessRpcBlockingStub
) {

    fun clearTransferMembers(transfer: ProjectTransfer) {

        val request =
            ClearTransferMembersRequest.newBuilder()
                .setTransferId(transfer.id.toString())
                .setProjectId(transfer.projectId.toString())
                .setPreviousOwnerId(transfer.previousOwnerId.toString())
                .setNewOwnerId(transfer.requesterId.toString())
                .build()

        InternalGrpcClient.execute {
            stub.withDeadlineAfter(5, TimeUnit.SECONDS).clearTransferMembers(request)
        }
    }

}
