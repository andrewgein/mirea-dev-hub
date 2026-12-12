package ru.mirea.dev.hub.profile.service.grpc

import io.grpc.Status
import io.grpc.stub.StreamObserver
import org.springframework.stereotype.Service
import ru.mirea.dev.hub.grpc.profile.ProfileExistsRequest
import ru.mirea.dev.hub.grpc.profile.ProfileExistsResponse
import ru.mirea.dev.hub.grpc.profile.ProfileRpcGrpc
import ru.mirea.dev.hub.profile.repository.ProfileRepository
import java.util.UUID

@Service
class ProfileGrpcService(
    private val profileRepository: ProfileRepository
) : ProfileRpcGrpc.ProfileRpcImplBase() {

    override fun exists(request: ProfileExistsRequest, responseObserver: StreamObserver<ProfileExistsResponse>) {

        val id = try {
            UUID.fromString(request.profileId)
        } catch (exception: IllegalArgumentException) {
            responseObserver.onError(
                Status.INVALID_ARGUMENT
                    .withDescription("Invalid profile ID")
                    .asRuntimeException()
            )
            return
        }

        val response = ProfileExistsResponse
            .newBuilder()
            .setExists(profileRepository.existsById(id))
            .build()

        responseObserver.onNext(response)
        responseObserver.onCompleted()
    }
}
