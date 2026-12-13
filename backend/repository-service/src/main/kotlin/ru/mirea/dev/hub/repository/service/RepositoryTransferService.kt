package ru.mirea.dev.hub.service

import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.client.GiteaClient
import ru.mirea.dev.hub.client.ProjectClient
import ru.mirea.dev.hub.model.RepositoryStatus
import ru.mirea.dev.hub.repository.GitRepositoryRepository
import java.util.UUID

@Service
class RepositoryTransferService(
    private val repository: GitRepositoryRepository,
    private val accountService: GiteaAccountService,
    private val projectClient: ProjectClient,
    private val giteaClient: GiteaClient,
    private val projectLock: ProjectLock
) {

    @Transactional
    fun prepare(projectId: UUID, newOwnerId: UUID, operationId: UUID) {
        projectLock.lock(projectId)
        if (projectClient.getActiveOperationId(projectId) != operationId) {
            throw conflict("Operation identity mismatch")
        }

        val target = accountService.findReady(newOwnerId)
        val repos = repository.findAllByProjectIdOrderByNameAsc(projectId)
        repos.forEach { repo ->

            if (repo.status != RepositoryStatus.READY || repo.giteaId == null) {
                throw conflict("Repository is not ready: ${repo.name}")
            }

            if (repository.existsByOwnerIdAndNameAndIdNot(newOwnerId, repo.name, repo.id)) {
                throw conflict("Repository name conflict: ${repo.name}")
            }

            val remote = giteaClient.findRepository(target.giteaUsername, repo.name)
            if (remote != null && remote.id != repo.giteaId) {
                throw conflict("Repository name conflict: ${repo.name}")
            }
        }
    }

    private fun conflict(message: String) = ResponseStatusException(HttpStatus.CONFLICT, message)
}
