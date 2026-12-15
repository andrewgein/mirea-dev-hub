package ru.mirea.dev.hub.controller

import jakarta.validation.Valid
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort
import org.springframework.data.web.PageableDefault
import org.springframework.data.web.PagedModel
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.*
import ru.mirea.dev.hub.controller.dto.CreateProjectRequest
import ru.mirea.dev.hub.controller.dto.ProjectResponse
import ru.mirea.dev.hub.controller.dto.UpdateProjectRequest
import ru.mirea.dev.hub.model.ProjectActor
import ru.mirea.dev.hub.model.ProjectStatus
import ru.mirea.dev.hub.model.ProjectType
import ru.mirea.dev.hub.service.ProjectService
import ru.mirea.dev.hub.grpc.project.ProjectSearchScope
import java.util.UUID

@RestController
@RequestMapping("/api/projects")
class ProjectController(
    private val projectService: ProjectService
) {

    @GetMapping
    fun getAll(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestParam(required = false) type: ProjectType?,
        @RequestParam(required = false) status: ProjectStatus?,
        @PageableDefault(size = 20, sort = ["createdAt", "id"], direction = Sort.Direction.DESC) pageable: Pageable
    ): PagedModel<ProjectResponse> {

        return PagedModel(projectService.findAll(
                actor = jwt.toActor(),
                type = type,
                status = status,
                pageable = pageable
            ).map {
                ProjectResponse.from(it)
            }
        )
    }

    @GetMapping("/owned")
    fun getOwned(
        @AuthenticationPrincipal jwt: Jwt,
        @PageableDefault(size = 20, sort = ["createdAt", "id"], direction = Sort.Direction.DESC) pageable: Pageable
    ): PagedModel<ProjectResponse> {

        return PagedModel(
            projectService.findOwned(ownerId = UUID.fromString(jwt.subject), pageable = pageable).map {
                ProjectResponse.from(it)
            }
        )
    }

    @GetMapping("/participating")
    fun getParticipating(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestParam(defaultValue = "PERSONAL") scope: ProjectSearchScope,
        @PageableDefault(size = 20, sort = ["createdAt", "id"], direction = Sort.Direction.DESC) pageable: Pageable
    ): PagedModel<ProjectResponse> = PagedModel(
        projectService.findPersonal(jwt.toActor(), scope, pageable).map { ProjectResponse.from(it) }
    )

    @GetMapping("/{id}")
    fun getById(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID): ProjectResponse {
        return ProjectResponse.from(
            projectService.findById(id = id, actor = jwt.toActor())
        )
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@AuthenticationPrincipal jwt: Jwt, @Valid @RequestBody request: CreateProjectRequest): ProjectResponse {

        return ProjectResponse.from(
            projectService.create(
                ownerId = UUID.fromString(jwt.subject),
                name = request.name,
                description = request.description,
                type = request.type,
                visibility = request.visibility
            )
        )
    }

    @PutMapping("/{id}")
    fun update(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID, @Valid @RequestBody request: UpdateProjectRequest): ProjectResponse {

        return ProjectResponse.from(
            projectService.update(
                id = id,
                actor = jwt.toActor(),
                name = request.name,
                description = request.description,
                type = request.type,
                status = request.status,
                visibility = request.visibility
            )
        )
    }

    @PostMapping("/{id}/archive")
    fun archive(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID): ProjectResponse {
        return ProjectResponse.from(
            projectService.archive(id = id, actor = jwt.toActor())
        )
    }

    private fun Jwt.toActor(): ProjectActor {
        return ProjectActor(
            id = UUID.fromString(subject),
            roles = getClaimAsStringList("roles") ?.toSet() ?: emptySet()
        )
    }

}
