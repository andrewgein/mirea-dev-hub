package ru.mirea.dev.hub.service.grpc

import io.grpc.Status
import io.grpc.stub.StreamObserver
import org.springframework.stereotype.Service
import ru.mirea.dev.hub.grpc.review.*
import ru.mirea.dev.hub.service.ReviewService
import java.util.UUID

@Service
class ReviewGrpcService(
    private val reviewService: ReviewService
) : ReviewRpcGrpc.ReviewRpcImplBase() {

    override fun getBlockingRequirements(
        request: GetBlockingRequirementsRequest,
        observer: StreamObserver<GetBlockingRequirementsResponse>
    ) {
        try {
            val count = reviewService.countBlockingRequirements(UUID.fromString(request.projectId))
            val response = GetBlockingRequirementsResponse.newBuilder()
                .setCount(count)
                .build()

            observer.onNext(response)
            observer.onCompleted()
        } catch (exception: IllegalArgumentException) {
            observer.onError(Status.INVALID_ARGUMENT.asRuntimeException())
        } catch (exception: Exception) {
            observer.onError(Status.INTERNAL.asRuntimeException())
        }
    }
}
