package ru.mirea.dev.hub.client

import org.springframework.stereotype.Component
import ru.mirea.dev.hub.grpc.review.GetBlockingRequirementsRequest
import ru.mirea.dev.hub.grpc.review.ReviewRpcGrpc
import java.util.UUID
import java.util.concurrent.TimeUnit

@Component
class ReviewClient(
    private val stub: ReviewRpcGrpc.ReviewRpcBlockingStub
) {
    fun countBlockingRequirements(projectId: UUID): Long {
        val request = GetBlockingRequirementsRequest.newBuilder()
            .setProjectId(projectId.toString())
            .build()

        return InternalGrpcClient.execute {
            stub.withDeadlineAfter(1000, TimeUnit.MILLISECONDS).getBlockingRequirements(request).count
        }
    }

}
