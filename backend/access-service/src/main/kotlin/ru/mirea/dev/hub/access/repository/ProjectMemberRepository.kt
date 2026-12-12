package ru.mirea.dev.hub.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import ru.mirea.dev.hub.model.ProjectMember
import java.util.UUID

interface ProjectMemberRepository : JpaRepository<ProjectMember, UUID> {
    fun findByProjectIdAndUserId(projectId: UUID, userId: UUID): ProjectMember?
    fun findAllByProjectIdAndActiveTrue(projectId: UUID): List<ProjectMember>
    @Query("""
        SELECT m.projectId
        FROM ProjectMember m
        WHERE m.userId = :userId
          AND m.active = true
    """)
    fun findMemberProjectIds(@Param("userId") userId: UUID): List<UUID>
}
