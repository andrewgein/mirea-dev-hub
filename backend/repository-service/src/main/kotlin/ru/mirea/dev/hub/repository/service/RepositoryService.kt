package ru.mirea.dev.hub.service

import com.fasterxml.jackson.databind.JsonNode
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.contracts.ProjectEvent
import ru.mirea.dev.hub.repository.GiteaAccountRepository
import ru.mirea.dev.hub.client.AccessClient
import ru.mirea.dev.hub.client.GiteaClient
import ru.mirea.dev.hub.client.ProjectClient
import ru.mirea.dev.hub.model.*
import ru.mirea.dev.hub.repository.GitRepositoryRepository
import java.util.Locale
import java.util.UUID

@Service
class RepositoryService(
    private val repository: GitRepositoryRepository,
    private val accessClient: AccessClient,
    private val giteaClient: GiteaClient,
    private val projectClient: ProjectClient,
    private val accountService: GiteaAccountService,
    private val projectLock: ProjectLock,
    private val accountRepository: GiteaAccountRepository
) {

    @Transactional
    fun create(projectId: UUID, name: String): GitRepository {
        projectLock.lock(projectId)
        accessClient.requirePermission(projectId, ProjectPermission.MANAGE_REPOSITORIES)
        val project = projectClient.getProject(projectId)
        if (projectClient.isLocked(projectId)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Project is temporarily locked")
        }

        val ownerId = UUID.fromString(project.ownerId)
        val owner = accountService.findReady(ownerId)
        val normalizedName = name.trim().lowercase(Locale.ROOT)

        if (normalizedName.endsWith(".git") || normalizedName.endsWith(".wiki")) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid repository name")
        }

        if (repository.existsByOwnerIdAndName(ownerId, normalizedName)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Repository name is already in use")
        }

        return try {
            repository.saveAndFlush(
                GitRepository(
                    id = UUID.randomUUID(),
                    projectId = projectId,
                    ownerId = ownerId,
                    ownerUsername = owner.giteaUsername,
                    name = normalizedName
                )
            )
        } catch (exception: DataIntegrityViolationException) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Repository name is already in use")
        }
    }

    @Transactional
    fun createDefault(event: ProjectEvent) {
        projectLock.lock(event.projectId)
        if (repository.findAllByProjectIdOrderByNameAsc(event.projectId).isNotEmpty()) {
            return
        }

        val project = projectClient.getProject(event.projectId)
        if (project.status == "ARCHIVED") {
            return
        }
        check(!projectClient.isLocked(event.projectId))

        val ownerId = UUID.fromString(project.ownerId)
        val owner = accountRepository.findById(ownerId).orElseThrow()

        val baseName = event.name
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .take(64)
            .trimEnd('-')
            .ifBlank { "project-${event.projectId}" }

        val name = if (repository.existsByOwnerIdAndName(ownerId, baseName)) {
            "project-${event.projectId}"
        } else {
            baseName
        }

        repository.save(
            GitRepository(
                id = UUID.randomUUID(),
                projectId = event.projectId,
                ownerId = ownerId,
                ownerUsername = owner.giteaUsername,
                name = name
            )
        )
    }

    @Transactional(readOnly = true)
    fun findAll(projectId: UUID): List<GitRepository> {
        accessClient.requirePermission(projectId, ProjectPermission.READ_REPOSITORY)
        return repository.findAllByProjectIdOrderByNameAsc(projectId)
    }

    @Transactional(readOnly = true)
    fun findById(id: UUID): GitRepository {
        val gitRepository = repository.findById(id).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "Repository not found")
        }
        accessClient.requirePermission(gitRepository.projectId, ProjectPermission.READ_REPOSITORY)
        return gitRepository
    }

    fun getBranches(id: UUID, page: Int): List<Map<String, Any?>> {
        val repo = getReadyRepository(id)
        return giteaClient
            .getBranches(repo.ownerUsername, repo.name, page)
            .map {
                mapOf(
                    "name" to it.path("name").asText(),
                    "commit" to it.path("commit").path("id").asText(),
                    "protected" to it.path("protected").asBoolean()
                )
            }
    }

    fun getCommits(id: UUID, page: Int): List<Map<String, Any?>> {
        val repo = getReadyRepository(id)
        return giteaClient
            .getCommits(repo.ownerUsername, repo.name, page)
            .map {
                mapOf(
                    "sha" to it.path("sha").asText(),
                    "message" to it.path("commit").path("message").asText(),
                    "author" to it.path("commit").path("author").path("name").asText(),
                    "createdAt" to it.path("created").asText()
                )
            }
    }

    fun getIssues(id: UUID, page: Int): List<Map<String, Any?>> {
        val repo = getReadyRepository(id)
        return giteaClient
            .getIssues(repo.ownerUsername, repo.name, page)
            .map { toIssue(it) }
    }

    fun getPullRequests(id: UUID, page: Int): List<Map<String, Any?>> {
        val repo = getReadyRepository(id)

        return giteaClient
            .getPullRequests(repo.ownerUsername, repo.name, page)
            .map {
                toIssue(it) + mapOf(
                    "merged" to it.path("merged").asBoolean()
                )
            }
    }

    fun createPullRequest(
        id: UUID,
        actorId: UUID,
        title: String,
        body: String,
        head: String,
        base: String
    ): Map<String, Any> {

        val repo = getReadyRepository(id)

        accessClient.requirePermission(repo.projectId, ProjectPermission.WRITE_REPOSITORY)

        if (head == base || ':' in head) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid source branch")
        }

        val username = getActorUsername(actorId)

        val pullRequest = giteaClient.createPullRequest(
            owner = repo.ownerUsername,
            repository = repo.name,
            actorUsername = username,
            title = title.trim(),
            body = body.trim(),
            head = head,
            base = base
        )

        return toPullRequest(pullRequest)
    }

    fun mergePullRequest(id: UUID, actorId: UUID, number: Long, headCommitId: String) {

        val repo = getReadyRepository(id)

        accessClient.requirePermission(repo.projectId, ProjectPermission.MANAGE_REPOSITORIES)

        giteaClient.mergePullRequest(
            owner = repo.ownerUsername,
            repository = repo.name,
            actorUsername = getActorUsername(actorId),
            number = number,
            headCommitId = headCommitId
        )
    }

    fun getPullRequest(id: UUID, number: Long): Map<String, Any> {

        val repo = getReadyRepository(id)

        return toPullRequest(giteaClient.getPullRequest(repo.ownerUsername, repo.name, number))
    }

    fun getPullRequestDiff(id: UUID, number: Long): String {
        val repo = getReadyRepository(id)
        return giteaClient.getPullRequestDiff(repo.ownerUsername, repo.name, number)
    }

    private fun getActorUsername(actorId: UUID): String {
        val account = accountService.findReady(actorId)
        val remote = giteaClient.getUserAs(account.giteaUsername)

        check(remote.id == account.giteaUserId)
        check(!remote.isAdmin)

        return account.giteaUsername
    }

    private fun toPullRequest(node: JsonNode): Map<String, Any> {
        return mapOf(
            "number" to node.path("number").asLong(),
            "title" to node.path("title").asText(),
            "body" to node.path("body").asText(),
            "state" to node.path("state").asText(),
            "merged" to node.path("merged").asBoolean(),
            "head" to node.path("head").path("ref").asText(),
            "base" to node.path("base").path("ref").asText(),
            "headCommitId" to node.path("head").path("sha").asText(),
            "author" to node.path("user").path("login").asText()
        )
    }

    private fun toIssue(node: JsonNode): Map<String, Any?> {
        return mapOf(
            "number" to node.path("number").asLong(),
            "title" to node.path("title").asText(),
            "body" to node.path("body").asText(),
            "state" to node.path("state").asText(),
            "author" to node.path("user").path("login").asText(),
            "htmlUrl" to node.path("html_url").asText(),
            "createdAt" to node.path("created_at").asText()
        )
    }

    private fun getReadyRepository(id: UUID): GitRepository {
        val repo = findById(id)

        if (repo.status != RepositoryStatus.READY) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Repository is not ready")
        }

        return repo
    }
}
