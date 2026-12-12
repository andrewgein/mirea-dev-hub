package ru.mirea.dev.hub.client

import org.springframework.stereotype.Component
import ru.mirea.dev.hub.grpc.profile.ProfileExistsRequest
import ru.mirea.dev.hub.grpc.profile.ProfileRpcGrpc
import java.util.UUID
import java.util.concurrent.TimeUnit

@Component
class ProfileClient(
    private val stub: ProfileRpcGrpc.ProfileRpcBlockingStub
) {

    fun exists(profileId: UUID): Boolean {
        val request = ProfileExistsRequest
            .newBuilder()
            .setProfileId(profileId.toString())
            .build()

        return InternalGrpcClient.execute {
            stub.withDeadlineAfter(500, TimeUnit.MILLISECONDS).exists(request).exists
        }
    }
}
