package ru.mirea.dev.hub.client

import org.springframework.http.HttpStatus
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.stereotype.Component
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.grpc.access.AccessRpcGrpc
import ru.mirea.dev.hub.grpc.access.GetPermissionsRequest
import ru.mirea.dev.hub.grpc.access.GetProjectParticipantsRequest
import ru.mirea.dev.hub.model.ProjectPermission
import java.util.UUID
import java.util.concurrent.TimeUnit

@Component
class AccessClient(
    private val stub: AccessRpcGrpc.AccessRpcBlockingStub
) {

    fun getPermissions(projectId: UUID): Set<ProjectPermission> {

        val jwt = SecurityContextHolder.getContext().authentication?.principal as? Jwt
            ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED)

        val request = GetPermissionsRequest
            .newBuilder()
            .setProjectId(projectId.toString())
            .build()

        val response = InternalGrpcClient.execute {
            InternalGrpcClient.withBearer(stub, jwt.tokenValue)
                .withDeadlineAfter(1500, TimeUnit.MILLISECONDS)
                .getPermissions(request)
        }

        return response.permissionsList
            .mapNotNull { permission ->
                ProjectPermission.entries.find { it.name == permission.name }
            }
            .toSet()
    }

    fun findProjectParticipants(projectId: UUID): Set<UUID> {
        val request = GetProjectParticipantsRequest.newBuilder()
            .setProjectId(projectId.toString())
            .build()

        val response = InternalGrpcClient.execute {
            stub.withDeadlineAfter(1500, TimeUnit.MILLISECONDS).getProjectParticipants(request)
        }

        return response.userIdsList.map(UUID::fromString).toSet()
    }

}
