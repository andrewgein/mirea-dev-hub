package ru.mirea.dev.hub.controller.dto

import ru.mirea.dev.hub.model.ProjectMember
import ru.mirea.dev.hub.model.ProjectRole
import java.time.Instant
import java.util.UUID

data class MemberResponse(
    val id: UUID,
    val projectId: UUID,
    val userId: UUID,

    val role: ProjectRole,

    val createdAt: Instant,
    val updatedAt: Instant

) {
    companion object {
        fun from(member: ProjectMember) =
            MemberResponse(
                id = requireNotNull(member.id),
                projectId = member.projectId,
                userId = member.userId,
                role = member.role,
                createdAt = member.createdAt,
                updatedAt = member.updatedAt
            )
    }
}
