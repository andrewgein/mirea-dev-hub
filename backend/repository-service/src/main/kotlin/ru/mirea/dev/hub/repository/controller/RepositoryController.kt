package ru.mirea.dev.hub.controller

import jakarta.validation.Valid
import jakarta.validation.constraints.Min
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import ru.mirea.dev.hub.controller.dto.CreateRepositoryRequest
import ru.mirea.dev.hub.controller.dto.RepositoryResponse
import ru.mirea.dev.hub.service.RepositoryService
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
        @Min(1) page: Int
    ) = repositoryService.getCommits(id, page)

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

}
