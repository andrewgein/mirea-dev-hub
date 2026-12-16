package ru.mirea.dev.hub.service

import org.springframework.http.HttpStatus
import ru.mirea.dev.hub.shared.notification.NotificationEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.client.ProfileClient
import ru.mirea.dev.hub.client.ProjectClient
import ru.mirea.dev.hub.model.*
import ru.mirea.dev.hub.model.event.ProjectMemberChangedEvent
import ru.mirea.dev.hub.repository.ProjectMemberRepository
import java.time.Instant
import java.util.UUID

@Service
class AccessService(
    private val memberRepository: ProjectMemberRepository,
    private val projectClient: ProjectClient,
    private val profileClient: ProfileClient,
    private val eventPublisher: EventPublisher,
    private val notificationEventPublisher: NotificationEventPublisher,
    private val projectLock: ProjectLock,
) {

    @Transactional(readOnly = true)
    fun getPermissions(projectId: UUID, actor: AccessActor): Set<ProjectPermission> {
        val project = projectClient.getProject(projectId)
        return resolvePermissions(project, actor)
    }

    @Transactional(readOnly = true)
    fun getRepositoryAccess(projectId: UUID): Map<UUID, Boolean> {
        val project = projectClient.getProject(projectId)
        val grants = memberRepository
            .findAllByProjectIdAndActiveTrue(projectId)
            .associate {
                it.userId to (ProjectPermission.WRITE_REPOSITORY in it.role.permissions)
            }
            .toMutableMap()

        grants[project.ownerId] = true
        return grants
    }

    @Transactional(readOnly = true)
    fun findMemberProjectIds(userId: UUID): List<UUID> {
        return memberRepository.findMemberProjectIds(userId)
    }

    @Transactional(readOnly = true)
    fun findMembers(projectId: UUID, actor: AccessActor): List<ProjectMember> {
        val project = projectClient.getProject(projectId)
        val permissions = resolvePermissions(project, actor)
        requirePermission(permissions, ProjectPermission.VIEW_MEMBERS)
        return memberRepository.findAllByProjectIdAndActiveTrue(projectId)
    }

    @Transactional(readOnly = true)
    fun findProjectParticipants(projectId: UUID): Set<UUID> {
        val project = projectClient.getProject(projectId)
        return memberRepository
            .findAllByProjectIdAndActiveTrue(projectId)
            .map { it.userId }
            .toSet() + project.ownerId
    }

    @Transactional
    fun setMember(projectId: UUID, userId: UUID, role: ProjectRole, actor: AccessActor): ProjectMember {
        projectLock.lock(projectId)
        if (projectClient.isLocked(projectId)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Project is temporarily locked")
        }
        val project = projectClient.getProject(projectId)
        requirePermission(resolvePermissions(project, actor), ProjectPermission.MANAGE_MEMBERS)

        if (project.ownerId == userId) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Project owner cannot be assigned a member role")
        }

        val existing = memberRepository.findByProjectIdAndUserId(projectId, userId)

        if (existing != null && existing.active && existing.role == role) {
            return existing
        }

        if (!profileClient.exists(userId)) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "User profile not found")
        }

        val member = existing ?: ProjectMember(
            projectId = projectId,
            userId = userId,
            role = role
        )

        member.role = role
        member.active = true
        member.updatedAt = Instant.now()

        val savedMember = memberRepository.saveAndFlush(member)

        eventPublisher.publish(ProjectMemberChangedEvent.from(savedMember))
        if (userId != actor.id) {
            val roleName = when (role) {
                ProjectRole.VIEWER -> "Наблюдатель"
                ProjectRole.DEVELOPER -> "Разработчик"
                ProjectRole.MAINTAINER -> "Сопровождающий"
            }

            notificationEventPublisher.publish(
                recipientId = userId,
                text = "Вам предоставлена роль «$roleName» в проекте"
            )
        }

        return savedMember
    }

    @Transactional
    fun removeMember(projectId: UUID, userId: UUID, actor: AccessActor) {
        projectLock.lock(projectId)
        if (projectClient.isLocked(projectId)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Project is temporarily locked")
        }
        val project = projectClient.getProject(projectId)
        requirePermission(resolvePermissions(project, actor), ProjectPermission.MANAGE_MEMBERS)

        if (project.ownerId == userId) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Project owner cannot be removed")
        }

        val member = memberRepository.findByProjectIdAndUserId(projectId, userId) ?: return

        if (!member.active) {
            return
        }

        member.active = false
        member.updatedAt = Instant.now()

        memberRepository.flush()

        eventPublisher.publish(ProjectMemberChangedEvent.from(member))
        if (userId != actor.id) {
            notificationEventPublisher.publish(
                recipientId = userId,
                text = "Ваша роль в проекте была отозвана"
            )
        }
    }

    private fun resolvePermissions(project: ProjectAccessInfo, actor: AccessActor): Set<ProjectPermission> {
        val permissions = resolveUnrestrictedPermissions(project, actor)
        return if (projectClient.isLocked(project.id)) {
            permissions.intersect(
                setOf(
                    ProjectPermission.READ_PROJECT,
                    ProjectPermission.READ_REPOSITORY,
                    ProjectPermission.VIEW_MEMBERS
                )
            )
        } else {
            permissions
        }
    }

    private fun resolveUnrestrictedPermissions(project: ProjectAccessInfo, actor: AccessActor): Set<ProjectPermission> {

        if (project.ownerId == actor.id) {
            return ProjectPermission.entries.toSet()
        }

        val member = memberRepository.findByProjectIdAndUserId(project.id, actor.id)

        val memberPermissions = if (member != null && member.active) {
            member.role.permissions
        } else {
            emptySet()
        }

        val visibilityPermissions = when {
            actor.isExpert && project.visibility in setOf("RESTRICTED", "UNIVERSITY") ->
                setOf(ProjectPermission.READ_PROJECT, ProjectPermission.READ_REPOSITORY)
            actor.isUniversityMember && project.visibility == "UNIVERSITY" ->
                setOf(ProjectPermission.READ_PROJECT, ProjectPermission.READ_REPOSITORY)
            actor.isAdmin ->
                setOf(ProjectPermission.READ_PROJECT)
            else -> emptySet()
        }

        return memberPermissions + visibilityPermissions
    }

    @Transactional(rollbackFor = [Exception::class])
    fun clearTransferMembers(transferId: UUID, projectId: UUID, previousOwnerId: UUID, newOwnerId: UUID) {
        require(previousOwnerId != newOwnerId)
        projectLock.lock(projectId)

        val operationId = projectClient.getActiveOperationId(projectId)
        if (operationId != transferId) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Operation identity mismatch")
        }

        val project = projectClient.getProject(projectId)
        if (project.ownerId != newOwnerId) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Unexpected project owner")
        }

        setOf(previousOwnerId, newOwnerId)
            .forEach { userId ->
                val member = memberRepository.findByProjectIdAndUserId(projectId, userId)
                if (member != null && member.active) {
                    member.active = false
                    member.updatedAt = Instant.now()

                    memberRepository.flush()

                    eventPublisher.publish(ProjectMemberChangedEvent.from(member))
                }
            }
    }

    private fun requirePermission(permissions: Set<ProjectPermission>, permission: ProjectPermission) {
        if (ProjectPermission.READ_PROJECT !in permissions) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found")
        }

        if (permission !in permissions) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied")
        }
    }
}
