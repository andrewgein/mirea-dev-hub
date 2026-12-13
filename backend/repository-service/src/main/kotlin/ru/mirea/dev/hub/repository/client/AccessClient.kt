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

    fun requirePermission(projectId: UUID, permission: ProjectPermission) {

        val jwt = SecurityContextHolder.getContext().authentication?.principal as? Jwt ?: throw ResponseStatusException(
            HttpStatus.UNAUTHORIZED
        )

        val request = GetPermissionsRequest
            .newBuilder()
            .setProjectId(projectId.toString())
            .build()

        val response = InternalGrpcClient.execute {

            InternalGrpcClient.withBearer(stub, jwt.tokenValue)
                .withDeadlineAfter(1500, TimeUnit.MILLISECONDS)
                .getPermissions(request)
        }

        val permissions = response.permissionsList.map { it.name }.toSet()
        if (ProjectPermission.READ_PROJECT.name !in permissions) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found")
        }

        if (permission.name !in permissions) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied")
        }
    }

    fun getRepositoryAccess(projectId: UUID): Map<UUID, Boolean> {
        val request = GetRepositoryAccessRequest
            .newBuilder()
            .setProjectId(projectId.toString())
            .build()

        val response = InternalGrpcClient.execute {
            stub.withDeadlineAfter(1500, TimeUnit.MILLISECONDS).getRepositoryAccess(request)
        }

        return response.grantsList
            .filter {
                it.level == RepositoryAccessLevel.READ || it.level == RepositoryAccessLevel.WRITE
            }
            .associate {
                UUID.fromString(it.userId) to (it.level == RepositoryAccessLevel.WRITE)
            }
    }
}
