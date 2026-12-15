package ru.mirea.dev.hub.client

import org.springframework.http.HttpStatus
import org.springframework.stereotype.Component
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.grpc.repository.*
import ru.mirea.dev.hub.model.PullRequestInfo
import ru.mirea.dev.hub.model.ReviewRequirement
import java.util.UUID
import java.util.concurrent.TimeUnit

@Component
class RepositoryClient(
    private val stub: RepositoryRpcGrpc.RepositoryRpcBlockingStub
) {

    fun requireReady(projectId: UUID, repositoryId: UUID) {
        val request = GetRepositoryRequest.newBuilder()
            .setProjectId(projectId.toString())
            .setRepositoryId(repositoryId.toString())
            .build()

        val response = InternalGrpcClient.execute {
            stub.withDeadlineAfter(1500, TimeUnit.MILLISECONDS).getRepository(request)
        }

        if (!response.ready) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Repository is not ready")
        }
    }

    fun validateReviewCommit(projectId: UUID, repositoryId: UUID, sha: String): String {
        val request = ValidateReviewCommitRequest.newBuilder()
            .setProjectId(projectId.toString())
            .setRepositoryId(repositoryId.toString())
            .setCommitSha(sha)
            .build()
        val response = InternalGrpcClient.execute {
            stub.withDeadlineAfter(25, TimeUnit.SECONDS).validateReviewCommit(request)
        }
        check(response.commitSha == sha)
        return response.commitSha
    }

    fun ensureIssue(requirement: ReviewRequirement): Long {

        val request = EnsureIssueRequest.newBuilder()
            .setProjectId(requirement.projectId.toString())
            .setRepositoryId(requirement.repositoryId.toString())
            .setRequirementId(requirement.id.toString())
            .setTitle(requirement.title)
            .setDescription(requirement.description)
            .build()

        return InternalGrpcClient.execute {
            stub.withDeadlineAfter(60, TimeUnit.SECONDS).ensureIssue(request).issueNumber
        }
    }

    fun getPullRequest(projectId: UUID, repositoryId: UUID, number: Long): PullRequestInfo {
        val request = GetPullRequestRequest.newBuilder()
            .setProjectId(projectId.toString())
            .setRepositoryId(repositoryId.toString())
            .setNumber(number)
            .build()

        val response = InternalGrpcClient.execute {
            stub.withDeadlineAfter(25, TimeUnit.SECONDS).getPullRequest(request)
        }

        return PullRequestInfo(
            number = response.number,
            title = response.title,
            state = response.state,
            merged = response.merged,
            headRef = response.headRef,
            baseRef = response.baseRef
        )
    }

}
