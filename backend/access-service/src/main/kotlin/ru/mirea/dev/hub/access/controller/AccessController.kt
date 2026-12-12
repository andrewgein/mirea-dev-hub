package ru.mirea.dev.hub.controller

import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.*
import ru.mirea.dev.hub.controller.dto.MemberResponse
import ru.mirea.dev.hub.controller.dto.UpdateMemberRequest
import ru.mirea.dev.hub.mapper.toAccessActor
import ru.mirea.dev.hub.model.ProjectPermission
import ru.mirea.dev.hub.service.AccessService
import java.util.UUID

@RestController
@RequestMapping("/api/access/projects/{projectId}")
class AccessController(
    private val accessService: AccessService
) {

    @GetMapping("/members")
    fun getMembers(@AuthenticationPrincipal jwt: Jwt, @PathVariable projectId: UUID): List<MemberResponse> {
        return accessService.findMembers(projectId, jwt.toAccessActor()).map {
            MemberResponse.from(it)
        }
    }

    @GetMapping("/permissions")
    fun getPermissions(@AuthenticationPrincipal jwt: Jwt, @PathVariable projectId: UUID): Set<ProjectPermission> {
        val permissions = accessService.getPermissions( projectId, jwt.toAccessActor())
        if (ProjectPermission.READ_PROJECT !in permissions) {
            throw org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found")
        }

        return permissions
    }

    @PutMapping("/members/{userId}")
    fun setMember(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @PathVariable userId: UUID,
        @Valid @RequestBody request: UpdateMemberRequest
    ): MemberResponse {

        return MemberResponse.from(
            accessService.setMember(
                projectId = projectId,
                userId = userId,
                role = request.role,
                actor = jwt.toAccessActor()
            )
        )
    }

    @DeleteMapping("/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun removeMember(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @PathVariable userId: UUID
    ) {

        accessService.removeMember(projectId = projectId, userId = userId, actor = jwt.toAccessActor())
    }
}
