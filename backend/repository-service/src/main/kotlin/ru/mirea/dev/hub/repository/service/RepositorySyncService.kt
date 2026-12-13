package ru.mirea.dev.hub.service

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.mirea.dev.hub.client.AccessClient
import ru.mirea.dev.hub.client.GiteaClient
import ru.mirea.dev.hub.client.ProjectClient
import ru.mirea.dev.hub.config.GiteaProperties
import ru.mirea.dev.hub.model.GitRepository
import ru.mirea.dev.hub.model.RepositoryStatus
import ru.mirea.dev.hub.repository.GiteaAccountRepository
import ru.mirea.dev.hub.repository.GitRepositoryRepository
import java.time.Instant
import java.util.UUID

@Service
class RepositorySyncService(
    private val repository: GitRepositoryRepository,
    private val accountRepository: GiteaAccountRepository,
    private val accessClient: AccessClient,
    private val projectClient: ProjectClient,
    private val giteaClient: GiteaClient,
    private val properties: GiteaProperties
) {

    private val logger = LoggerFactory.getLogger(RepositorySyncService::class.java)

    @Transactional
    fun synchronizeNext(): Boolean {
        val repo = repository.findNextForSynchronization() ?: return false
        try {
            check(projectClient.getOwnerId(repo.projectId) == repo.ownerId) {
                "Repository ownership transfer is required"
            }

            ensureRepositoryExists(repo)
            synchronizePermissions(repo)

            repo.status = RepositoryStatus.READY
            repo.nextSyncAt = Instant.now().plusSeconds(60)
        } catch (exception: Exception) {
            repo.status = RepositoryStatus.SYNC_ERROR
            repo.nextSyncAt = Instant.now().plusSeconds(15)

            logger.warn("Repository synchronization failed: {}, {}", repo.id, exception.javaClass.simpleName)
        }

        return true
    }

    @Transactional
    fun scheduleSynchronization(projectId: UUID) {
        repository.scheduleSynchronization(projectId)
    }

    private fun ensureRepositoryExists(repo: GitRepository) {
        val owner = accountRepository.findById(repo.ownerId).orElseThrow()
        val ownerGiteaId = requireNotNull(owner.giteaUserId)
        val marker = "Dev Hub repository: ${repo.id}"
        val existing = giteaClient.findRepository(owner = repo.ownerUsername, name = repo.name)
        val remote = existing ?: run {
            check(repo.giteaId == null) {
                "Existing Git repository disappeared"
            }

            giteaClient.createRepository(
                owner = repo.ownerUsername,
                name = repo.name,
                description = marker
            )
        }

        check(remote.privateRepository)
        check(remote.owner.id == ownerGiteaId)
        check(remote.name.equals(repo.name, true))

        if (repo.giteaId == null) {
            check(remote.description == marker) { "Repository ownership conflict" }
        } else {
            check(repo.giteaId == remote.id) { "Repository ID mismatch" }
        }

        repo.giteaId = remote.id
        repo.cloneUrl = "${properties.publicUrl.trimEnd('/')}/" + "${repo.ownerUsername}/${repo.name}.git"
    }

    private fun synchronizePermissions(repo: GitRepository) {
        val grants = accessClient.getRepositoryAccess(repo.projectId).filterKeys { it != repo.ownerId }
        val owner = accountRepository.findById(repo.ownerId).orElseThrow()
        val accounts = accountRepository.findAllById(grants.keys)
        val desired = accounts.mapNotNull { account ->
            val giteaUserId = account.giteaUserId
                ?: return@mapNotNull null

            val user = giteaClient.findUser(
                account.giteaUsername
            )

            if (user?.id != giteaUserId) {
                return@mapNotNull null
            }

            user.id to Pair(
                user.login,
                grants.getValue(account.userId)
            )

        }.toMap()

        val current = giteaClient.findCollaborators(owner = repo.ownerUsername, repository = repo.name)

        current
            .filter { it.id != owner.giteaUserId && it.id !in desired.keys }
            .forEach {
                giteaClient.removeCollaborator(
                    owner = repo.ownerUsername,
                    repository = repo.name,
                    username = it.login
                )
            }

        desired.values.forEach { (username, writable) ->
            giteaClient.setCollaborator(
                owner = repo.ownerUsername,
                repository = repo.name,
                username = username,
                writable = writable
            )
        }
    }

}
