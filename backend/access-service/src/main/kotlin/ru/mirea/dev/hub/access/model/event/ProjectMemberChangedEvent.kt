package ru.mirea.dev.hub.model.event

import ru.mirea.dev.hub.model.ProjectMember
import ru.mirea.dev.hub.model.ProjectRole
import java.time.Instant
import java.util.UUID

data class ProjectMemberChangedEvent(
    val memberId: UUID,
    val projectId: UUID,
    val userId: UUID,

    val role: ProjectRole?,
    val active: Boolean,

    val version: Long,

    val eventId: UUID = UUID.randomUUID(),
    val occurredAt: Instant = Instant.now()
) {
    companion object {
        fun from(member: ProjectMember) =
            ProjectMemberChangedEvent(
                memberId = requireNotNull(member.id),
                projectId = member.projectId,
                userId = member.userId,
                role = member.role.takeIf {
                    member.active
                },
                active = member.active,
                version = requireNotNull(member.version)
            )
    }
}
