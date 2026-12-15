package ru.mirea.dev.hub.service

import com.fasterxml.jackson.databind.JsonNode
import io.grpc.Context
import io.grpc.Status
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.client.GiteaClient
import ru.mirea.dev.hub.config.GiteaProperties
import ru.mirea.dev.hub.model.GitRepository
import ru.mirea.dev.hub.model.RepositoryStatus
import ru.mirea.dev.hub.repository.GitRepositoryRepository
import java.util.UUID

@Service
class ReviewRepositoryService(
    private val repository: GitRepositoryRepository,
    private val giteaClient: GiteaClient,
    private val properties: GiteaProperties
) {

    @Transactional(readOnly = true)
    fun findRepository(projectId: UUID, repositoryId: UUID): GitRepository {
        val repo = repository.findById(repositoryId).orElseThrow {
            notFound()
        }

        if (repo.projectId != projectId) {
            throw notFound()
        }

        return repo
    }

    @Transactional
    fun ensureIssue(
        projectId: UUID,
        repositoryId: UUID,
        requirementId: UUID,
        title: String,
        description: String
    ): Long {

        val repo = repository.findByIdForUpdate(repositoryId) ?: throw notFound()

        if (repo.projectId != projectId) {
            throw notFound()
        }

        requireReady(repo)

        val marker = "<!-- devhub-requirement:$requirementId -->"

        for (page in 1..1000) {
            checkCancellation()

            val issues = giteaClient.getIssues(repo.ownerUsername, repo.name, page)
            check(issues.isArray)
            val existing = issues.firstOrNull {
                it.path("body").asText().trimEnd().endsWith(marker)
            }

            if (existing != null) {
                check(
                    existing.path("user").path("login").asText().equals(properties.adminUsername, ignoreCase = true)
                ) {
                    "Unexpected issue author"
                }

                return existing.path("number").asLong().also { check(it > 0) }
            }

            if (issues.isEmpty) {
                checkCancellation()
                val issue = giteaClient.createIssue(
                    owner = repo.ownerUsername,
                    repository = repo.name,
                    title = title,
                    body = "$description\n\n$marker"
                )

                return issue.path("number").asLong().also { check(it > 0) }
            }
        }

        error("Issue pagination limit exceeded")
    }

    @Transactional(readOnly = true)
    fun getPullRequest(projectId: UUID, repositoryId: UUID, number: Long): JsonNode {

        val repo = findRepository(projectId, repositoryId)

        requireReady(repo)

        return giteaClient.getPullRequest(
            owner = repo.ownerUsername,
            repository = repo.name,
            number = number
        )
    }

    @Transactional(readOnly = true)
    fun validateReviewCommit(projectId: UUID, repositoryId: UUID, sha: String): String {
        require(sha.matches(Regex("[0-9a-f]{40}|[0-9a-f]{64}")))
        val repo = findRepository(projectId, repositoryId)
        requireReady(repo)
        val actual = giteaClient.getCommit(repo.ownerUsername, repo.name, sha).path("sha").asText()
        if (actual != sha) throw ResponseStatusException(HttpStatus.CONFLICT, "Commit not found in repository")
        return actual
    }

    private fun requireReady(repo: GitRepository) {

        if (repo.status != RepositoryStatus.READY || repo.giteaId == null) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Repository is not ready")
        }

        val remote = giteaClient.findRepository(repo.ownerUsername, repo.name) ?: throw notFound()

        check(remote.id == repo.giteaId)
        check(remote.privateRepository)
    }

    private fun checkCancellation() {

        if (Context.current().isCancelled) {
            throw Status.CANCELLED.asRuntimeException()
        }
    }

    private fun notFound() =
        ResponseStatusException(HttpStatus.NOT_FOUND, "Repository not found")
}
