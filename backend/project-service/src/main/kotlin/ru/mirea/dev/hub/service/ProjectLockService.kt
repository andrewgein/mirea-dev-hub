package ru.mirea.dev.hub.service

import jakarta.persistence.EntityManager
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.model.ProjectLock
import ru.mirea.dev.hub.repository.ProjectLockRepository
import ru.mirea.dev.hub.repository.ProjectRepository
import java.util.UUID

@Service
class ProjectLockService(
    private val lockRepository: ProjectLockRepository,
    private val projectRepository: ProjectRepository,
    private val entityManager: EntityManager
) {

    @Transactional
    fun lock(projectId: UUID, operationId: UUID) {
        lockProjectRow(projectId)
        val existing = lockRepository.findById(operationId).orElse(null)

        if (existing != null) {
            if (existing.projectId != projectId) {
                throw conflict("Operation identity mismatch")
            }
            if (existing.released) {
                throw conflict("Operation already finished")
            }
            return
        }

        if (lockRepository.existsByProjectIdAndReleasedFalse(projectId)) {
            throw conflict("Project is already locked")
        }

        entityManager.persist(ProjectLock(projectId = projectId, operationId = operationId))
    }

    @Transactional
    fun unlock(projectId: UUID, operationId: UUID) {
        lockProjectRow(projectId)

        val lock = lockRepository.findById(operationId).orElseThrow {
            conflict("Operation not found")
        }

        if (lock.projectId != projectId) {
            throw conflict("Operation identity mismatch")
        }

        if (lock.released) {
            return
        }

        lock.released = true
    }

    @Transactional(readOnly = true)
    fun findActiveOperationId(projectId: UUID): UUID? {
        return lockRepository.findByProjectIdAndReleasedFalse(projectId)?.operationId
    }

    fun requireUnlocked(projectId: UUID) {
        if (lockRepository.existsByProjectIdAndReleasedFalse(projectId)) {
            throw conflict("Project is temporarily locked")
        }
    }

    fun requireLockedBy(projectId: UUID, operationId: UUID) {
        val lock = lockRepository.findByProjectIdAndReleasedFalse(projectId)

        if (lock?.operationId != operationId) {
            throw conflict("Project is not locked by this operation")
        }
    }

    private fun lockProjectRow(projectId: UUID) {

        projectRepository.findByIdForUpdate(projectId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found")
    }

    private fun conflict(message: String) =
        ResponseStatusException(HttpStatus.CONFLICT, message)
}
