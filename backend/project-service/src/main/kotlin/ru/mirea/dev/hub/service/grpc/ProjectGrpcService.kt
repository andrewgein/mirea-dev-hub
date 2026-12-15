package ru.mirea.dev.hub.service.grpc

import io.grpc.Status
import io.grpc.stub.StreamObserver
import org.springframework.stereotype.Service
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtException
import ru.mirea.dev.hub.config.GrpcServerConfig
import ru.mirea.dev.hub.model.ProjectActor
import ru.mirea.dev.hub.service.ProjectService
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.grpc.project.*
import ru.mirea.dev.hub.model.Project
import ru.mirea.dev.hub.repository.ProjectRepository
import ru.mirea.dev.hub.service.ProjectLockService
import ru.mirea.dev.hub.service.ProjectOwnershipService
import java.util.UUID

@Service
class ProjectGrpcService(
    private val repository: ProjectRepository,
    private val lockService: ProjectLockService,
    private val ownershipService: ProjectOwnershipService,
    private val projectService: ProjectService,
    private val jwtDecoder: JwtDecoder
) : ProjectRpcGrpc.ProjectRpcImplBase() {

    override fun getProject(request: GetProjectRequest, observer: StreamObserver<GetProjectResponse>) =
        execute(observer) {
            repository.findById(UUID.fromString(request.projectId)).orElseThrow {
                Status.NOT_FOUND.asRuntimeException()
            }.toGrpc()
        }

    override fun getProjectLock(request: GetProjectLockRequest, observer: StreamObserver<GetProjectLockResponse>) =
        execute(observer) {
            val operationId = lockService.findActiveOperationId(UUID.fromString(request.projectId))
            GetProjectLockResponse.newBuilder().setOperationId(operationId?.toString() ?: "").build()
        }

    override fun lockProject(request: ProjectLockRequest, observer: StreamObserver<ProjectOperationResponse>) =
        execute(observer) {

            lockService.lock(
                projectId = UUID.fromString(request.projectId),
                operationId = UUID.fromString(request.operationId)
            )

            ProjectOperationResponse.getDefaultInstance()
        }

    override fun unlockProject(request: ProjectLockRequest, observer: StreamObserver<ProjectOperationResponse>) =

        execute(observer) {
            lockService.unlock(
                projectId = UUID.fromString(request.projectId),
                operationId = UUID.fromString(request.operationId)
            )

            ProjectOperationResponse.getDefaultInstance()
        }

    override fun changeOwner(request: ChangeOwnerRequest, observer: StreamObserver<GetProjectResponse>) =
        execute(observer) {
            ownershipService.changeOwner(
                projectId = UUID.fromString(request.projectId),
                operationId = UUID.fromString(request.operationId),
                expectedOwnerId = UUID.fromString(request.expectedOwnerId),
                newOwnerId = UUID.fromString(request.newOwnerId)
            ).toGrpc()
        }

    override fun getVisibleProjects(
        request: GetVisibleProjectsRequest,
        observer: StreamObserver<GetVisibleProjectsResponse>
    ) =
        execute(observer) {
            require(request.projectIdsCount <= 100)
            val authorization = GrpcServerConfig.AUTHORIZATION.get()
                ?: throw Status.UNAUTHENTICATED.asRuntimeException()

            if (!authorization.startsWith("Bearer ")) {
                throw Status.UNAUTHENTICATED.asRuntimeException()
            }

            val token = authorization.removePrefix("Bearer ")
            val jwt = try {
                jwtDecoder.decode(token)
            } catch (exception: JwtException) {
                throw Status.UNAUTHENTICATED.asRuntimeException()
            }

            val actor = ProjectActor(
                id = UUID.fromString(jwt.subject),
                roles = jwt.getClaimAsStringList("roles")?.toSet() ?: emptySet()
            )

            val projects = projectService.findVisibleByIds(
                ids = request.projectIdsList.map(UUID::fromString),
                actor = actor,
                token = token,
                scope = request.scope
            )

            GetVisibleProjectsResponse.newBuilder()
                .setScope(request.scope)
                .addAllProjects(projects.map { project ->
                    VisibleProject.newBuilder()
                        .setProjectId(requireNotNull(project.id).toString())
                        .setOwnerId(project.ownerId.toString())
                        .setName(project.name)
                        .setDescription(project.description)
                        .setType(project.type.name)
                        .setStatus(project.status.name)
                        .setVisibility(project.visibility.name)
                        .setCreatedAt(project.createdAt.toString())
                        .setUpdatedAt(project.updatedAt.toString())
                        .setVersion(requireNotNull(project.version))
                        .build()
                }).build()
        }

    private fun Project.toGrpc(): GetProjectResponse =
        GetProjectResponse.newBuilder()
            .setProjectId(requireNotNull(id).toString())
            .setOwnerId(ownerId.toString())
            .setVisibility(visibility.name)
            .setStatus(status.name)
            .build()

    private fun <T> execute(observer: StreamObserver<T>, operation: () -> T) {
        try {
            observer.onNext(operation())
            observer.onCompleted()
        } catch (exception: io.grpc.StatusRuntimeException) {
            observer.onError(exception)
        } catch (exception: IllegalArgumentException) {
            observer.onError(Status.INVALID_ARGUMENT.asRuntimeException())
        } catch (exception: ResponseStatusException) {
            val status = when (exception.statusCode.value()) {
                404 -> Status.NOT_FOUND
                409 -> Status.FAILED_PRECONDITION
                else -> Status.INTERNAL
            }
            observer.onError(status.asRuntimeException())
        } catch (exception: Exception) {
            observer.onError(Status.INTERNAL.asRuntimeException())
        }
    }
}
