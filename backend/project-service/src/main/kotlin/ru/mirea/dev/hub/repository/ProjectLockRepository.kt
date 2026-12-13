package ru.mirea.dev.hub.repository

import org.springframework.data.jpa.repository.JpaRepository
import ru.mirea.dev.hub.model.ProjectLock
import java.util.UUID

interface ProjectLockRepository : JpaRepository<ProjectLock, UUID> {
    fun findByProjectIdAndReleasedFalse( projectId: UUID): ProjectLock?
    fun existsByProjectIdAndReleasedFalse( projectId: UUID): Boolean
}
