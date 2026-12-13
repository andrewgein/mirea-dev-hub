package ru.mirea.dev.hub.grpc

import io.grpc.Status
import io.grpc.StatusRuntimeException
import io.grpc.stub.StreamObserver
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtException
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.config.GrpcServerConfig
import ru.mirea.dev.hub.grpc.access.*
import ru.mirea.dev.hub.mapper.toAccessActor
import ru.mirea.dev.hub.model.AccessActor
import ru.mirea.dev.hub.service.AccessService
import java.util.UUID

@Service
class AccessGrpcService(
    private val accessService: AccessService,
    private val jwtDecoder: JwtDecoder
) : AccessRpcGrpc.AccessRpcImplBase() {

    override fun getPermissions(
        request: GetPermissionsRequest,
        responseObserver: StreamObserver<GetPermissionsResponse>
    ) {

        execute(responseObserver) {
            val permissions = accessService.getPermissions(
                projectId = UUID.fromString(request.projectId),
                actor = getActor()
            )
            GetPermissionsResponse.newBuilder()
                .addAllPermissions(permissions.map { Permission.valueOf(it.name) })
                .build()
        }
    }

    override fun listMemberProjects(
        request: ListMemberProjectsRequest,
        responseObserver: StreamObserver<ListMemberProjectsResponse>
    ) {

        execute(responseObserver) {
            val actor = getActor()
            val projectIds = accessService.findMemberProjectIds(actor.id)

            ListMemberProjectsResponse.newBuilder()
                .addAllProjectIds(projectIds.map { it.toString() })
                .build()
        }
    }

    override fun getRepositoryAccess(
        request: GetRepositoryAccessRequest,
        responseObserver: StreamObserver<GetRepositoryAccessResponse>
    ) {
        execute(responseObserver) {
            val grants = accessService.getRepositoryAccess(UUID.fromString(request.projectId))

            GetRepositoryAccessResponse.newBuilder()
                .addAllGrants(
                    grants.map { (userId, writable) ->
                        RepositoryGrant.newBuilder()
                            .setUserId(userId.toString())
                            .setLevel(
                                if (writable) {
                                    RepositoryAccessLevel.WRITE
                                } else {
                                    RepositoryAccessLevel.READ
                                }
                            ).build()
                    }
                ).build()
        }
    }

    override fun clearTransferMembers(
        request: ClearTransferMembersRequest,
        observer: StreamObserver<ClearTransferMembersResponse>
    ) =
        execute(observer) {

            accessService.clearTransferMembers(
                transferId = UUID.fromString(request.transferId),
                projectId = UUID.fromString(request.projectId),
                previousOwnerId = UUID.fromString(request.previousOwnerId),
                newOwnerId = UUID.fromString(request.newOwnerId)
            )

            ClearTransferMembersResponse.getDefaultInstance()
        }

    override fun getProjectParticipants(
        request: GetProjectParticipantsRequest,
        observer: StreamObserver<GetProjectParticipantsResponse>
    ) =
        execute(observer) {
            val participants = accessService.findProjectParticipants(UUID.fromString(request.projectId))
            GetProjectParticipantsResponse.newBuilder()
                .addAllUserIds(participants.map(UUID::toString))
                .build()
        }

    private fun getActor(): AccessActor {
        val authorization = GrpcServerConfig.AUTHORIZATION.get()
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw Status.UNAUTHENTICATED.asRuntimeException()
        }

        return try {
            jwtDecoder.decode(authorization.removePrefix("Bearer ")).toAccessActor()
        } catch (exception: JwtException) {
            throw Status.UNAUTHENTICATED.asRuntimeException()
        } catch (exception: IllegalArgumentException) {
            throw Status.UNAUTHENTICATED.asRuntimeException()
        }
    }

    private fun <T> execute(observer: StreamObserver<T>, operation: () -> T) {
        try {
            observer.onNext(operation())
            observer.onCompleted()
        } catch (exception: StatusRuntimeException) {
            observer.onError(exception)
        } catch (exception: ResponseStatusException) {
            val status = when (exception.statusCode.value()) {
                400 -> Status.INVALID_ARGUMENT
                401 -> Status.UNAUTHENTICATED
                403 -> Status.PERMISSION_DENIED
                404 -> Status.NOT_FOUND
                409 -> Status.ABORTED
                503 -> Status.UNAVAILABLE
                504 -> Status.DEADLINE_EXCEEDED
                else -> Status.INTERNAL
            }

            observer.onError(status.asRuntimeException())
        } catch (exception: IllegalArgumentException) {
            observer.onError(Status.INVALID_ARGUMENT.asRuntimeException())
        } catch (exception: Exception) {
            observer.onError(Status.INTERNAL.asRuntimeException())
        }
    }
}
