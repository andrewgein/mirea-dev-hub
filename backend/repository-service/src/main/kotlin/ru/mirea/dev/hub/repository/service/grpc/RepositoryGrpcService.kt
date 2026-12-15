package ru.mirea.dev.hub.service.grpc

import io.grpc.Status
import io.grpc.StatusRuntimeException
import io.grpc.stub.StreamObserver
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClientResponseException
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.grpc.repository.*
import ru.mirea.dev.hub.model.RepositoryStatus
import ru.mirea.dev.hub.service.ReviewRepositoryService
import ru.mirea.dev.hub.service.RepositoryTransferService
import ru.mirea.dev.hub.service.RepositorySyncService
import java.util.UUID

@Service
class RepositoryGrpcService(
    private val reviewRepositoryService: ReviewRepositoryService,
    private val repositoryTransferService: RepositoryTransferService,
    private val repositorySyncService: RepositorySyncService
) : RepositoryRpcGrpc.RepositoryRpcImplBase() {

    override fun getRepository(request: GetRepositoryRequest, observer: StreamObserver<GetRepositoryResponse>) =
        execute(observer) {

            val repo = reviewRepositoryService.findRepository(
                UUID.fromString(request.projectId),
                UUID.fromString(request.repositoryId)
            )

            GetRepositoryResponse.newBuilder()
                .setRepositoryId(repo.id.toString())
                .setProjectId(repo.projectId.toString())
                .setReady(repo.status == RepositoryStatus.READY)
                .build()
        }

    override fun validateReviewCommit(
        request: ValidateReviewCommitRequest,
        observer: StreamObserver<ValidateReviewCommitResponse>
    ) = execute(observer) {
        val sha = reviewRepositoryService.validateReviewCommit(
            UUID.fromString(request.projectId), UUID.fromString(request.repositoryId), request.commitSha
        )
        ValidateReviewCommitResponse.newBuilder().setCommitSha(sha).build()
    }

    override fun ensureIssue(request: EnsureIssueRequest, observer: StreamObserver<EnsureIssueResponse>) =
        execute(observer) {
            require(request.title.isNotBlank())
            require(request.title.length <= 255)
            require(request.description.length <= 10000)

            val number = reviewRepositoryService.ensureIssue(
                projectId = UUID.fromString(request.projectId),
                repositoryId = UUID.fromString(request.repositoryId),
                requirementId = UUID.fromString(request.requirementId),
                title = request.title,
                description = request.description
            )

            EnsureIssueResponse.newBuilder().setIssueNumber(number).build()
        }

    override fun getPullRequest(
        request: GetPullRequestRequest,
        observer: StreamObserver<GetPullRequestResponse>
    ) = execute(observer) {

        require(request.number > 0)

        val pullRequest =
            reviewRepositoryService.getPullRequest(
                projectId = UUID.fromString(request.projectId),
                repositoryId = UUID.fromString(request.repositoryId),
                number = request.number
            )

        GetPullRequestResponse.newBuilder()
            .setNumber(pullRequest.path("number").asLong())
            .setTitle(pullRequest.path("title").asText())
            .setState(pullRequest.path("state").asText())
            .setMerged(pullRequest.path("merged").asBoolean())
            .setHeadRef(pullRequest.path("head").path("ref").asText())
            .setBaseRef(pullRequest.path("base").path("ref").asText())
            .build()
    }


    override fun prepareTransfer(request: PrepareTransferRequest, observer: StreamObserver<PrepareTransferResponse>) =
        execute(observer) {

            repositoryTransferService.prepare(
                projectId = UUID.fromString(request.projectId),
                newOwnerId = UUID.fromString(request.newOwnerId),
                operationId = UUID.fromString(request.operationId)
            )

            PrepareTransferResponse.getDefaultInstance()
        }

    override fun transferNextRepository(
        request: TransferNextRepositoryRequest,
        observer: StreamObserver<TransferProgressResponse>
    ) =
        execute(observer) {
            val (total, completed) =
                repositorySyncService.transferNext(
                    projectId = UUID.fromString(request.projectId),
                    operationId = UUID.fromString(request.operationId),
                    newOwnerId = UUID.fromString(request.newOwnerId)
                )

            TransferProgressResponse.newBuilder()
                .setTotal(total)
                .setCompleted(completed)
                .build()
        }


    private fun <T> execute(observer: StreamObserver<T>, operation: () -> T) {

        try {
            observer.onNext(operation())
            observer.onCompleted()
        } catch (exception: StatusRuntimeException) {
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
        } catch (exception: RestClientResponseException) {
            val status = when (
                exception.statusCode.value()
            ) {
                404 -> Status.NOT_FOUND
                409, 422 -> Status.FAILED_PRECONDITION
                else -> Status.UNAVAILABLE
            }
            observer.onError(status.asRuntimeException())
        } catch (exception: Exception) {
            observer.onError(
                Status.INTERNAL.asRuntimeException()
            )
        }
    }
}
