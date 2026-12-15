package ru.mirea.dev.hub.service

import com.fasterxml.jackson.databind.JsonNode
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.contracts.ProjectEvent
import ru.mirea.dev.hub.controller.dto.RepositoryBrowserResponse
import ru.mirea.dev.hub.controller.dto.RepositoryEntryResponse
import ru.mirea.dev.hub.controller.dto.RepositoryFileResponse
import org.springframework.web.client.RestClientResponseException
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

    fun getBrowser(id: UUID): RepositoryBrowserResponse {
        val repo = getReadyRepository(id)
        val remote = giteaClient.findRepository(repo.ownerUsername, repo.name)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Git repository not found")
        return RepositoryBrowserResponse(remote.defaultBranch?.takeIf { it.isNotBlank() }, remote.empty)
    }

    fun getTree(id: UUID, ref: String, path: String): List<RepositoryEntryResponse> {
        val repo = getReadyRepository(id)
        validateBrowserInput(ref, path, true)
        val response = readGitea { giteaClient.getContents(repo.ownerUsername, repo.name, ref, path) }
        val entries = response.path("dir_contents")
        if (!entries.isArray) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Path is not a directory")
        }
        return entries.map { toEntry(it) }.sortedWith(
            compareBy<RepositoryEntryResponse> { it.type != "dir" }.thenBy { it.name.lowercase(Locale.ROOT) }.thenBy { it.name }
        )
    }

    fun getFile(id: UUID, ref: String, path: String): RepositoryFileResponse {
        val repo = getReadyRepository(id)
        validateBrowserInput(ref, path, false)
        val response = readGitea { giteaClient.getContents(repo.ownerUsername, repo.name, ref, path) }
        val node = response.path("file_contents")
        if (!node.isObject) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Path is not a file")
        }
        val entry = toEntry(node)
        if (entry.type != "file") return RepositoryFileResponse(entry, null, "UNSUPPORTED_TYPE")
        if (entry.size > RepositoryPreview.MAX_BYTES) return RepositoryFileResponse(entry, null, "TOO_LARGE")
        if (!entry.sha.matches(Regex("[0-9a-fA-F]{40}|[0-9a-fA-F]{64}"))) {
            throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "Invalid Git blob SHA")
        }
        // Fetch by immutable SHA, not a mutable branch or a URL supplied by Gitea.
        val blob = readGitea { giteaClient.getBlob(repo.ownerUsername, repo.name, entry.sha) }
        if (blob.path("size").asLong(entry.size) > RepositoryPreview.MAX_BYTES) {
            return RepositoryFileResponse(entry, null, "TOO_LARGE")
        }
        if (blob.path("encoding").asText() != "base64" || !blob.path("content").isTextual) {
            return RepositoryFileResponse(entry, null, "UNAVAILABLE")
        }
        val content = RepositoryPreview.decode(blob.path("content").asText())
        return RepositoryFileResponse(entry, content, if (content == null) "BINARY" else null)
    }

    private fun validateBrowserInput(ref: String, path: String, allowRoot: Boolean) {
        if (!RepositoryPreview.validRef(ref) || !RepositoryPreview.validPath(path, allowRoot)) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid Git ref or path")
        }
    }

    private fun toEntry(node: JsonNode): RepositoryEntryResponse {
        return RepositoryEntryResponse(
            name = node.path("name").asText(),
            path = node.path("path").asText(),
            type = node.path("type").asText(),
            sha = node.path("sha").asText(),
            size = node.path("size").asLong()
        )
    }

    private fun <T> readGitea(operation: () -> T): T {
        return try {
            operation()
        } catch (exception: RestClientResponseException) {
            when (exception.statusCode.value()) {
                404 -> throw ResponseStatusException(HttpStatus.NOT_FOUND, "Git ref or path not found")
                409 -> throw ResponseStatusException(HttpStatus.CONFLICT, "Git repository or ref is not ready")
                else -> throw exception
            }
        }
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

    fun getCommits(id: UUID, page: Int, ref: String? = null): List<Map<String, Any?>> {
        val repo = getReadyRepository(id)
        if (ref != null && !RepositoryPreview.validRef(ref)) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid Git ref")
        }
        return giteaClient
            .getCommits(repo.ownerUsername, repo.name, page, ref)
            .map {
                mapOf(
                    "sha" to it.path("sha").asText(),
                    "message" to it.path("commit").path("message").asText(),
                    "author" to it.path("commit").path("author").path("name").asText(),
                    "createdAt" to it.path("created").asText()
                )
            }
    }

    fun getCommit(id: UUID, sha: String): Map<String, Any> {
        val repo = getReadyRepository(id)
        requireCommitSha(sha)
        val commit = readGitea { giteaClient.getCommit(repo.ownerUsername, repo.name, sha, includeFiles = true) }
        if (!commit.path("sha").asText().equals(sha, ignoreCase = true)) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Commit not found")
        }
        val author = commit.path("commit").path("author")
        return mapOf(
            "sha" to commit.path("sha").asText(),
            "message" to commit.path("commit").path("message").asText(),
            "author" to author.path("name").asText(),
            "createdAt" to commit.path("created").asText().ifBlank { author.path("date").asText() },
            "parents" to commit.path("parents").map { it.path("sha").asText() },
            "files" to commit.path("files").map { it.path("filename").asText() }.filter { it.isNotBlank() }
        )
    }

    fun getCommitDiff(id: UUID, sha: String): Map<String, Any> {
        val repo = getReadyRepository(id)
        requireCommitSha(sha)
        val (content, truncated) = giteaClient.getCommitDiff(repo.ownerUsername, repo.name, sha)
        return mapOf("content" to content, "truncated" to truncated)
    }

    private fun requireCommitSha(sha: String) {
        if (!sha.matches(Regex("[0-9a-f]{40}|[0-9a-f]{64}"))) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid commit SHA")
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
