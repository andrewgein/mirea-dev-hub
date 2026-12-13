package ru.mirea.dev.hub.client

import org.springframework.http.HttpStatus
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.stereotype.Component
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.grpc.access.*
import ru.mirea.dev.hub.model.ProjectPermission
import java.util.UUID
import java.util.concurrent.TimeUnit

@Component
class AccessClient(
    private val stub: AccessRpcGrpc.AccessRpcBlockingStub
) {

    fun getPermissions(projectId: UUID): Set<ProjectPermission> {
        val request = GetPermissionsRequest.newBuilder()
            .setProjectId(projectId.toString())
            .build()

        val response = InternalGrpcClient.execute {
            authenticatedStub().withDeadlineAfter(1500, TimeUnit.MILLISECONDS).getPermissions(request)
        }

        return response.permissionsList
            .mapNotNull { permission ->
                ProjectPermission.entries.find { it.name == permission.name }
            }.toSet()
    }

    fun findMemberProjectIds(): List<UUID> {
        val response = InternalGrpcClient.execute {
            authenticatedStub().withDeadlineAfter(1500, TimeUnit.MILLISECONDS)
                .listMemberProjects(ListMemberProjectsRequest.getDefaultInstance())
        }

        return response.projectIdsList.map { UUID.fromString(it) }
    }

    fun findMemberProjectIds(token: String): Set<UUID> {
        val response = InternalGrpcClient.execute {
            InternalGrpcClient.withBearer(stub, token)
                .withDeadlineAfter(1500, TimeUnit.MILLISECONDS)
                .listMemberProjects(ListMemberProjectsRequest.getDefaultInstance())
        }

        return response.projectIdsList.map(UUID::fromString).toSet()
    }

    private fun authenticatedStub(): AccessRpcGrpc.AccessRpcBlockingStub {
        val authentication = SecurityContextHolder.getContext().authentication
        val jwt = authentication?.principal as? Jwt ?: throw ResponseStatusException(
            HttpStatus.UNAUTHORIZED,
            "User authentication required"
        )

        return InternalGrpcClient.withBearer(stub, jwt.tokenValue)
    }
}
