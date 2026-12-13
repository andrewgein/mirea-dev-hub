package ru.mirea.dev.hub.service

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.mirea.dev.hub.client.RepositoryClient
import ru.mirea.dev.hub.repository.RequirementRepository
import java.time.Instant

@Service
class RequirementSyncService(
    private val repository: RequirementRepository,
    private val repositoryClient: RepositoryClient,
    private val eventPublisher: EventPublisher
) {

    private val logger = LoggerFactory.getLogger(RequirementSyncService::class.java)

    @Transactional
    fun synchronizeNext(): Boolean {

        val requirement = repository.findNextPendingIssue() ?: return false
        val issueNumber = try {
            repositoryClient.ensureIssue(requirement)
        } catch (exception: Exception) {
            requirement.nextSyncAt = Instant.now().plusSeconds(60)
            logger.warn("Issue synchronization failed: {}, {}", requirement.id, exception.javaClass.simpleName)
            return true
        }

        check(issueNumber > 0)

        requirement.issueNumber = issueNumber
        requirement.updatedAt = Instant.now()

        repository.flush()

        eventPublisher.publish("REQUIREMENT_ISSUE_CREATED", requirement, null)

        return true
    }
}
