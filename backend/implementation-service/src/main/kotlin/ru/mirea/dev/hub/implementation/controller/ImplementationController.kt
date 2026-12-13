package ru.mirea.dev.hub.controller

import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.data.domain.PageRequest
import org.springframework.data.web.PagedModel
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.*
import ru.mirea.dev.hub.controller.dto.*
import ru.mirea.dev.hub.model.ImplementationActor
import ru.mirea.dev.hub.service.ImplementationService
import java.util.UUID

@RestController
@RequestMapping("/api/implementation/projects/{projectId}")
class ImplementationController(
    private val implementationService: ImplementationService
) {

    @GetMapping
    fun getImplementation(@PathVariable projectId: UUID): ImplementationResponse {
        return ImplementationResponse.from(projectId, implementationService.findByProjectId(projectId))
    }

    @GetMapping("/history")
    fun getHistory(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) size: Int
    ): PagedModel<TransitionResponse> {
        val result = implementationService.findHistory(
            projectId = projectId,
            actor = jwt.toActor(),
            pageable = PageRequest.of(page, size)
        )

        return PagedModel(result.map { TransitionResponse.from(it) })
    }

    @PostMapping("/transitions")
    fun transition(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @Valid @RequestBody request: TransitionRequest
    ): ImplementationResponse {
        return ImplementationResponse.from(
            projectId,
            implementationService.transition(
                projectId = projectId,
                target = request.status,
                comment = request.comment,
                expectedVersion = request.expectedVersion,
                actor = jwt.toActor()
            )
        )
    }

    private fun Jwt.toActor(): ImplementationActor {
        return ImplementationActor(
            id = UUID.fromString(subject),
            roles = getClaimAsStringList("roles")?.toSet() ?: emptySet()
        )
    }

}
