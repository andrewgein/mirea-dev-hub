package ru.mirea.dev.hub.service.grpc

import io.grpc.Status
import io.grpc.stub.StreamObserver
import org.springframework.stereotype.Service
import ru.mirea.dev.hub.grpc.project.GetProjectRequest
import ru.mirea.dev.hub.grpc.project.GetProjectResponse
import ru.mirea.dev.hub.grpc.project.ProjectRpcGrpc
import ru.mirea.dev.hub.repository.ProjectRepository
import java.util.UUID

@Service
class ProjectGrpcService(
    private val projectRepository: ProjectRepository
) : ProjectRpcGrpc.ProjectRpcImplBase() {

    override fun getProject(request: GetProjectRequest, responseObserver: StreamObserver<GetProjectResponse>) {

        val id = try {
            UUID.fromString(request.projectId)
        } catch (exception: IllegalArgumentException) {

            responseObserver.onError(
                Status.INVALID_ARGUMENT
                    .withDescription("Invalid project ID")
                    .asRuntimeException()
            )

            return
        }

        val project = projectRepository.findById(id).orElse(null)
        if (project == null) {
            responseObserver.onError(Status.NOT_FOUND.withDescription("Project not found").asRuntimeException())
            return
        }

        val response = GetProjectResponse.newBuilder()
            .setProjectId(id.toString())
            .setOwnerId(project.ownerId.toString())
            .setVisibility(project.visibility.name)
            .setStatus(project.status.name)
            .build()

        responseObserver.onNext(response)
        responseObserver.onCompleted()
    }
}
