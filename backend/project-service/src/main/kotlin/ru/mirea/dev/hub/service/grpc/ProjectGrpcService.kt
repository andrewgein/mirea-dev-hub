package ru.mirea.dev.hub.service.grpc

import io.grpc.Status
import io.grpc.stub.StreamObserver
import org.springframework.stereotype.Service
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
    private val ownershipService: ProjectOwnershipService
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
            val status = when (
                exception.statusCode.value()
            ) {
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
