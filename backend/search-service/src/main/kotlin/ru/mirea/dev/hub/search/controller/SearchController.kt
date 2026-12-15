package ru.mirea.dev.hub.controller

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.Size
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.grpc.project.ProjectSearchScope
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.*
import ru.mirea.dev.hub.controller.dto.SearchResponse
import ru.mirea.dev.hub.model.*
import ru.mirea.dev.hub.service.SearchService
import java.util.UUID

@RestController
@RequestMapping("/api/search")
class SearchController(
    private val searchService: SearchService
) {

    @GetMapping("/projects")
    fun searchProjects(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestParam(required = false) @Size(max = 255) q: String?,
        @RequestParam(required = false) type: ProjectType?,
        @RequestParam(required = false) status: ProjectStatus?,
        @RequestParam(required = false) implementationStatus: ImplementationStatus?,
        @RequestParam(required = false) ownerId: UUID?,
        @RequestParam(defaultValue = "RELEVANCE") sort: SearchSort,
        @RequestParam(defaultValue = "0") @Min(0) @Max(999) offset: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(50) limit: Int,
        @RequestParam(defaultValue = "GLOBAL") scope: ProjectSearchScope
    ): SearchResponse {
        if (scope == ProjectSearchScope.UNRECOGNIZED) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid project scope")
        }
        val query = SearchQuery(
            query = q?.trim()?.takeIf { it.isNotEmpty() },
            type = type,
            status = status,
            implementationStatus = implementationStatus,
            ownerId = ownerId,
            sort = sort,
            offset = offset,
            limit = limit,
            scope = scope
        )

        return SearchResponse.from(
            result = searchService.search(query, jwt.tokenValue),
            offset = offset
        )
    }
}
