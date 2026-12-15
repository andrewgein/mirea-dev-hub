package ru.mirea.dev.hub.controller

import jakarta.validation.Valid
import jakarta.validation.constraints.Min
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import ru.mirea.dev.hub.controller.dto.CreateRepositoryRequest
import ru.mirea.dev.hub.controller.dto.RepositoryResponse
import ru.mirea.dev.hub.service.RepositoryService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import jakarta.validation.constraints.Positive
import ru.mirea.dev.hub.controller.dto.CreatePullRequestRequest
import ru.mirea.dev.hub.controller.dto.MergePullRequestRequest
import java.util.UUID

@RestController
@RequestMapping("/api/repositories")
class RepositoryController(
    private val repositoryService: RepositoryService
) {

    @GetMapping("/project/{projectId}")
    fun getAll(@PathVariable projectId: UUID): List<RepositoryResponse> {
        return repositoryService.findAll(projectId)
            .map { RepositoryResponse.from(it) }
    }

    @PostMapping("/project/{projectId}")
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun create(
        @PathVariable projectId: UUID,
        @Valid @RequestBody request: CreateRepositoryRequest
    ): RepositoryResponse {
        return RepositoryResponse.from(
            repositoryService.create(projectId, request.name)
        )
    }

    @GetMapping("/{id}")
    fun getById(@PathVariable id: UUID): RepositoryResponse {
        return RepositoryResponse.from(repositoryService.findById(id))
    }

    @GetMapping("/{id}/browser")
    fun getBrowser(@PathVariable id: UUID) = repositoryService.getBrowser(id)

    @GetMapping("/{id}/tree")
    fun getTree(
        @PathVariable id: UUID,
        @RequestParam ref: String,
        @RequestParam(defaultValue = "") path: String
    ) = repositoryService.getTree(id, ref, path)

    @GetMapping("/{id}/file")
    fun getFile(
        @PathVariable id: UUID,
        @RequestParam ref: String,
        @RequestParam path: String
    ) = repositoryService.getFile(id, ref, path)

    @GetMapping("/{id}/branches")
    fun getBranches(
        @PathVariable id: UUID,
        @RequestParam(defaultValue = "1")
        @Min(1) page: Int
    ) = repositoryService.getBranches(id, page)

    @GetMapping("/{id}/commits")
    fun getCommits(
        @PathVariable id: UUID,
        @RequestParam(defaultValue = "1")
        @Min(1) page: Int,
        @RequestParam(required = false) ref: String?
    ) = repositoryService.getCommits(id, page, ref)

    @GetMapping("/{id}/commits/{sha}")
    fun getCommit(@PathVariable id: UUID, @PathVariable sha: String) = repositoryService.getCommit(id, sha)

    @GetMapping("/{id}/commits/{sha}/diff")
    fun getCommitDiff(@PathVariable id: UUID, @PathVariable sha: String) = repositoryService.getCommitDiff(id, sha)

    @GetMapping("/{id}/issues")
    fun getIssues(
        @PathVariable id: UUID,
        @RequestParam(defaultValue = "1")
        @Min(1) page: Int
    ) = repositoryService.getIssues(id, page)

    @GetMapping("/{id}/pulls")
    fun getPullRequests(
        @PathVariable id: UUID,
        @RequestParam(defaultValue = "1")
        @Min(1) page: Int
    ) = repositoryService.getPullRequests(id, page)

    @PostMapping("/{id}/pulls")
    @ResponseStatus(HttpStatus.CREATED)
    fun createPullRequest(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable id: UUID,
        @Valid @RequestBody request: CreatePullRequestRequest
    ) = repositoryService.createPullRequest(
        id = id,
        actorId = UUID.fromString(jwt.subject),
        title = request.title,
        body = request.body,
        head = request.head,
        base = request.base
    )

    @GetMapping("/{id}/pulls/{number}")
    fun getPullRequest(
        @PathVariable id: UUID,
        @PathVariable @Positive number: Long
    ) = repositoryService.getPullRequest(id, number)

    @GetMapping("/{id}/pulls/{number}/diff", produces = ["text/plain"])
    fun getPullRequestDiff(
        @PathVariable id: UUID,
        @PathVariable @Positive number: Long
    ) = repositoryService.getPullRequestDiff(id, number)

    @PostMapping("/{id}/pulls/{number}/merge")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun mergePullRequest(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable id: UUID,
        @PathVariable
        @Positive number: Long,
        @Valid @RequestBody request: MergePullRequestRequest
    ) {

        repositoryService.mergePullRequest(
            id = id,
            actorId = UUID.fromString(jwt.subject),
            number = number,
            headCommitId = request.headCommitId
        )
    }

}
