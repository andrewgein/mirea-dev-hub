package ru.mirea.dev.hub.client

import com.fasterxml.jackson.databind.JsonNode
import org.springframework.http.HttpHeaders
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientResponseException
import ru.mirea.dev.hub.config.GiteaProperties
import ru.mirea.dev.hub.model.gitea.GiteaRepository
import ru.mirea.dev.hub.model.gitea.GiteaUser

@Component
class GiteaClient(
    private val giteaRestClient: RestClient,
    private val properties: GiteaProperties
) {

    private val authorization: String
        get() = "token ${properties.adminToken}"

    fun createUser(username: String, email: String, password: String): GiteaUser {
        return requireNotNull(
            giteaRestClient.post()
                .uri("/admin/users")
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .body(
                    mapOf(
                        "username" to username,
                        "email" to email,
                        "password" to password,
                        "must_change_password" to false,
                        "send_notify" to false,
                        "visibility" to "private"
                    )
                )
                .retrieve()
                .body(GiteaUser::class.java)
        )
    }

    fun findUser(username: String): GiteaUser? {
        return nullableOnNotFound {
            giteaRestClient.get()
                .uri("/users/{username}", username)
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .retrieve()
                .body(GiteaUser::class.java)
        }
    }

    fun getUserAs(username: String): GiteaUser {
        return requireNotNull(
            giteaRestClient.get()
                .uri("/user")
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .header("Sudo", username)
                .retrieve()
                .body(GiteaUser::class.java)
        )
    }

    fun updatePassword(username: String, password: String) {
        giteaRestClient.patch()
            .uri("/admin/users/{username}", username)
            .header(HttpHeaders.AUTHORIZATION, authorization)
            .body(
                mapOf(
                    "password" to password,
                    "must_change_password" to false
                )
            )
            .retrieve()
            .toBodilessEntity()
    }

    fun createRepository(owner: String, name: String, description: String): GiteaRepository {
        return requireNotNull(
            giteaRestClient.post()
                .uri("/admin/users/{username}/repos", owner)
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .body(
                    mapOf(
                        "name" to name,
                        "description" to description,
                        "private" to true,
                        "auto_init" to true,
                        "default_branch" to "main"
                    )
                )
                .retrieve()
                .body(GiteaRepository::class.java)
        )
    }

    fun findRepository(owner: String, name: String): GiteaRepository? {
        return nullableOnNotFound {
            giteaRestClient.get()
                .uri("/repos/{owner}/{repo}", owner, name)
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .header("Sudo", owner)
                .retrieve()
                .body(GiteaRepository::class.java)
        }
    }

    fun setCollaborator(owner: String, repository: String, username: String, writable: Boolean) {
        giteaRestClient.put()
            .uri("/repos/{owner}/{repo}/collaborators/{user}", owner, repository, username)
            .header(HttpHeaders.AUTHORIZATION, authorization)
            .header("Sudo", owner)
            .body(
                mapOf("permission" to if (writable) "write" else "read")
            )
            .retrieve()
            .toBodilessEntity()
    }

    fun removeCollaborator(owner: String, repository: String, username: String) {
        nullableOnNotFound {
            giteaRestClient.delete()
                .uri("/repos/{owner}/{repo}/collaborators/{user}", owner, repository, username)
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .header("Sudo", owner)
                .retrieve()
                .toBodilessEntity()
        }
    }

    fun findCollaborators(owner: String, repository: String): List<GiteaUser> {
        val result = mutableListOf<GiteaUser>()
        for (page in 1..1000) {
            val users = requireNotNull(
                giteaRestClient.get()
                    .uri("/repos/{owner}/{repo}/collaborators" + "?page={page}&limit=50", owner, repository, page)
                    .header(HttpHeaders.AUTHORIZATION, authorization)
                    .header("Sudo", owner)
                    .retrieve()
                    .body(Array<GiteaUser>::class.java)
            )

            if (users.isEmpty()) {
                return result
            }

            result.addAll(users)
        }

        error("Collaborator pagination limit exceeded")
    }

    fun getCommit(owner: String, repository: String, sha: String, includeFiles: Boolean = false): JsonNode =
        requireNotNull(
            giteaRestClient.get()
                .uri(
                    "/repos/{owner}/{repo}/git/commits/{sha}?stat=false&verification=false&files={files}",
                    owner,
                    repository,
                    sha,
                    includeFiles
                )
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .header("Sudo", owner)
                .retrieve()
                .body(JsonNode::class.java)
        )

    fun getCommitDiff(owner: String, repository: String, sha: String): Pair<String, Boolean> {
        val maxBytes = 512 * 1024
        return giteaRestClient.get()
            .uri("/repos/{owner}/{repo}/git/commits/{sha}.diff", owner, repository, sha)
            .header(HttpHeaders.AUTHORIZATION, authorization)
            .header("Sudo", owner)
            .exchange { _, response ->
                if (!response.statusCode.is2xxSuccessful) {
                    throw org.springframework.web.server.ResponseStatusException(
                        when (response.statusCode.value()) {
                            404 -> org.springframework.http.HttpStatus.NOT_FOUND
                            409, 422 -> org.springframework.http.HttpStatus.CONFLICT
                            else -> org.springframework.http.HttpStatus.BAD_GATEWAY
                        }, "Unable to read commit diff"
                    )
                }
                val bytes = response.body.readNBytes(maxBytes + 1)
                val truncated = bytes.size > maxBytes
                val content = String(bytes, 0, minOf(bytes.size, maxBytes), Charsets.UTF_8)
                content to truncated
            } ?: error("Empty Gitea response")
    }

    fun getBranches(owner: String, repository: String, page: Int): JsonNode {
        return getRepositoryData(owner, repository, "/branches?page={page}&limit=20", page)
    }

    fun getCommits(owner: String, repository: String, page: Int, ref: String? = null): JsonNode {
        if (ref == null) return getRepositoryData(owner, repository, "/commits?page={page}&limit=20", page)
        return requireNotNull(
            giteaRestClient.get()
                .uri(
                    "/repos/{owner}/{repo}/commits?page={page}&limit=20&sha={ref}&stat=false&verification=false&files=false",
                    owner,
                    repository,
                    page,
                    ref
                )
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .header("Sudo", owner)
                .retrieve()
                .body(JsonNode::class.java)
        )
    }

    fun getIssues(owner: String, repository: String, page: Int): JsonNode {
        return getRepositoryData(owner, repository, "/issues?type=issues&state=all&page={page}&limit=20", page)
    }

    fun getPullRequests(owner: String, repository: String, page: Int): JsonNode {
        return getRepositoryData(owner, repository, "/pulls?state=all&page={page}&limit=20", page)
    }

    fun createPullRequest(
        owner: String,
        repository: String,
        actorUsername: String,
        title: String,
        body: String,
        head: String,
        base: String
    ): JsonNode {
        return requireNotNull(
            giteaRestClient.post()
                .uri("/repos/{owner}/{repo}/pulls", owner, repository)
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .header("Sudo", actorUsername)
                .body(mapOf("title" to title, "body" to body, "head" to head, "base" to base))
                .retrieve()
                .body(JsonNode::class.java)
        )
    }

    fun mergePullRequest(owner: String, repository: String, actorUsername: String, number: Long, headCommitId: String) {
        giteaRestClient.post()
            .uri("/repos/{owner}/{repo}/pulls/{index}/merge", owner, repository, number)
            .header(HttpHeaders.AUTHORIZATION, authorization)
            .header("Sudo", actorUsername)
            .body(mapOf("Do" to "merge", "head_commit_id" to headCommitId))
            .retrieve()
            .toBodilessEntity()
    }

    fun getPullRequestDiff(owner: String, repository: String, number: Long): String {
        return giteaRestClient.get()
            .uri("/repos/{owner}/{repo}/pulls/{index}.diff", owner, repository, number)
            .header(HttpHeaders.AUTHORIZATION, authorization)
            .header("Sudo", owner)
            .retrieve()
            .body(String::class.java)
            .orEmpty()
    }

    fun createIssue(owner: String, repository: String, title: String, body: String): JsonNode {
        return requireNotNull(
            giteaRestClient.post()
                .uri("/repos/{owner}/{repo}/issues", owner, repository)
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .body(
                    mapOf(
                        "title" to title,
                        "body" to body
                    )
                )
                .retrieve()
                .body(JsonNode::class.java)
        )
    }

    fun getPullRequest(owner: String, repository: String, number: Long): JsonNode {
        return requireNotNull(
            giteaRestClient.get()
                .uri("/repos/{owner}/{repo}/pulls/{index}", owner, repository, number)
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .header("Sudo", owner)
                .retrieve()
                .body(JsonNode::class.java)
        )
    }

    fun transferRepository(owner: String, repository: String, newOwner: String) {
        giteaRestClient.post()
            .uri("/repos/{owner}/{repo}/transfer", owner, repository)
            .header(HttpHeaders.AUTHORIZATION, authorization)
            .body(mapOf("new_owner" to newOwner))
            .retrieve()
            .toBodilessEntity()
    }

    fun getContents(owner: String, repository: String, ref: String, path: String): JsonNode {
        return requireNotNull(
            giteaRestClient.get()
                .uri { builder ->
                    val values = mutableMapOf<String, Any>("owner" to owner, "repo" to repository, "ref" to ref)
                    builder.path("/repos/{owner}/{repo}/contents-ext")
                    if (path.isNotEmpty()) {
                        path.split('/').forEachIndexed { index, segment ->
                            val key = "part$index"
                            values[key] = segment
                            builder.pathSegment("{$key}")
                        }
                    }
                    builder.queryParam("ref", "{ref}").build(values)
                }
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .header("Sudo", owner)
                .retrieve()
                .body(JsonNode::class.java)
        )
    }

    fun getBlob(owner: String, repository: String, sha: String): JsonNode {
        return requireNotNull(
            giteaRestClient.get()
                .uri("/repos/{owner}/{repo}/git/blobs/{sha}", owner, repository, sha)
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .header("Sudo", owner)
                .retrieve()
                .body(JsonNode::class.java)
        )
    }

    private fun getRepositoryData(owner: String, repository: String, path: String, page: Int): JsonNode {

        return requireNotNull(
            giteaRestClient.get()
                .uri("/repos/{owner}/{repo}$path", owner, repository, page)
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .header("Sudo", owner)
                .retrieve()
                .body(JsonNode::class.java)
        )
    }

    private fun <T> nullableOnNotFound(operation: () -> T?): T? {
        return try {
            operation()
        } catch (exception: RestClientResponseException) {
            if (exception.statusCode.value() == 404) {
                null
            } else {
                throw exception
            }
        }
    }

}
