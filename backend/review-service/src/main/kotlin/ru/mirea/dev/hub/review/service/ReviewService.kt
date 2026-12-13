package ru.mirea.dev.hub.service

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpStatus
import ru.mirea.dev.hub.shared.notification.NotificationEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.client.AccessClient
import ru.mirea.dev.hub.client.ProjectClient
import ru.mirea.dev.hub.client.RepositoryClient
import ru.mirea.dev.hub.model.*
import ru.mirea.dev.hub.repository.AssessmentRepository
import ru.mirea.dev.hub.repository.RequirementActionRepository
import ru.mirea.dev.hub.repository.RequirementRepository
import java.time.Instant
import java.util.UUID

@Service
class ReviewService(
    private val requirementRepository: RequirementRepository,
    private val assessmentRepository: AssessmentRepository,
    private val actionRepository: RequirementActionRepository,
    private val accessClient: AccessClient,
    private val repositoryClient: RepositoryClient,
    private val projectClient: ProjectClient,
    private val notificationEventPublisher: NotificationEventPublisher,
    private val eventPublisher: EventPublisher
) {

    @Transactional(readOnly = true)
    fun findRequirements(projectId: UUID, actor: ReviewActor, pageable: Pageable): Page<ReviewRequirement> {
        requireReadAccess(projectId, actor)
        return requirementRepository.findAllByProjectIdOrderByCreatedAtDesc(projectId, pageable)
    }

    @Transactional(readOnly = true)
    fun findRequirement(projectId: UUID, requirementId: UUID, actor: ReviewActor): ReviewRequirement {
        requireReadAccess(projectId, actor)
        return getRequirement(projectId, requirementId)
    }

    @Transactional(readOnly = true)
    fun findHistory(
        projectId: UUID,
        requirementId: UUID,
        actor: ReviewActor,
        pageable: Pageable
    ): Page<RequirementAction> {

        requireReadAccess(projectId, actor)
        getRequirement(projectId, requirementId)

        return actionRepository.findAllByRequirementIdOrderByCreatedAtDesc(requirementId, pageable)
    }

    @Transactional
    fun createRequirement(
        projectId: UUID,
        repositoryId: UUID,
        title: String,
        description: String,
        mandatory: Boolean,
        actor: ReviewActor
    ): ReviewRequirement {

        requireReviewer(projectId, actor)
        repositoryClient.requireReady(projectId, repositoryId)
        val requirement = requirementRepository.saveAndFlush(
            ReviewRequirement(
                projectId = projectId,
                repositoryId = repositoryId,
                authorId = actor.id,
                title = title.trim(),
                description = description.trim(),
                mandatory = mandatory
            )
        )

        recordAction(requirement, actor.id, "CREATED")

        eventPublisher.publish("REQUIREMENT_CREATED", requirement, actor.id)

        notifyParticipants(
            projectId = projectId,
            actorId = actor.id,
            text = "Эксперт добавил требование «${requirement.title}»"
        )
        return requirement
    }

    @Transactional
    fun submit(
        projectId: UUID,
        requirementId: UUID,
        pullRequestNumber: Long,
        expectedVersion: Long,
        actor: ReviewActor
    ): ReviewRequirement {

        val permissions = requireReadAccess(projectId, actor)

        if (ProjectPermission.WRITE_REPOSITORY !in permissions) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Write permission required")
        }

        val requirement = getRequirement(projectId, requirementId)

        requireVersion(requirement, expectedVersion)

        if (requirement.status !in setOf(RequirementStatus.OPEN, RequirementStatus.SUBMITTED) ||
            requirement.issueNumber == null
        ) {
            throw conflict("Requirement cannot be submitted")
        }

        val pullRequest = repositoryClient.getPullRequest(
            projectId = projectId,
            repositoryId = requirement.repositoryId,
            number = pullRequestNumber
        )

        if (pullRequest.state != "open" && !pullRequest.merged) {
            throw conflict("Pull request is closed without merge")
        }

        if (requirement.status == RequirementStatus.SUBMITTED &&
            requirement.pullRequestNumber == pullRequestNumber
        ) {
            return requirement
        }

        requirement.status = RequirementStatus.SUBMITTED
        requirement.pullRequestNumber = pullRequestNumber
        requirement.submittedBy = actor.id
        requirement.updatedAt = Instant.now()
        requirementRepository.flush()

        recordAction(requirement, actor.id, "SUBMITTED")

        eventPublisher.publish("REQUIREMENT_SUBMITTED", requirement, actor.id)

        if (requirement.authorId != actor.id) {
            notificationEventPublisher.publish(
                recipientId = requirement.authorId,
                text = "Требование «${requirement.title}» отправлено на проверку"
            )
        }

        return requirement
    }

    @Transactional
    fun decide(
        projectId: UUID,
        requirementId: UUID,
        decision: RequirementDecision,
        comment: String?,
        expectedVersion: Long,
        actor: ReviewActor
    ): ReviewRequirement {

        requireReviewer(projectId, actor)

        val requirement = getRequirement(projectId, requirementId)

        requireVersion(requirement, expectedVersion)

        val normalizedComment = comment?.trim()?.takeIf { it.isNotEmpty() }
        if (requirement.status in setOf(RequirementStatus.ACCEPTED, RequirementStatus.WAIVED)
        ) {
            throw conflict("Requirement is already resolved")
        }

        when (decision) {
            RequirementDecision.ACCEPT -> {

                requireSubmitted(requirement)

                val pullRequest =
                    repositoryClient.getPullRequest(
                        projectId = projectId,
                        repositoryId = requirement.repositoryId,
                        number = requireNotNull(requirement.pullRequestNumber)
                    )

                if (!pullRequest.merged) {
                    throw conflict("Pull request must be merged")
                }

                requirement.status = RequirementStatus.ACCEPTED
            }

            RequirementDecision.RETURN -> {
                requireSubmitted(requirement)
                requireComment(normalizedComment)
                requirement.status = RequirementStatus.OPEN
            }

            RequirementDecision.WAIVE -> {
                requireComment(normalizedComment)
                requirement.status = RequirementStatus.WAIVED
            }
        }

        requirement.decisionBy = actor.id
        requirement.decisionComment = normalizedComment
        requirement.updatedAt = Instant.now()

        requirementRepository.flush()

        recordAction(
            requirement = requirement,
            actorId = actor.id,
            action = decision.name,
            comment = normalizedComment
        )

        eventPublisher.publish("REQUIREMENT_${requirement.status.name}", requirement, actor.id)

        val text = when (decision) {
            RequirementDecision.ACCEPT -> "Эксперт принял требование «${requirement.title}»"
            RequirementDecision.RETURN -> "Требование «${requirement.title}» возвращено на доработку"
            RequirementDecision.WAIVE -> "Эксперт снял требование «${requirement.title}»"
        }
        notifyParticipants(projectId = projectId, actorId = actor.id, text = text)

        return requirement
    }

    @Transactional(readOnly = true)
    fun getSubmittedPullRequest(projectId: UUID, requirementId: UUID, actor: ReviewActor): PullRequestInfo {

        requireReadAccess(projectId, actor)

        val requirement = getRequirement(projectId, requirementId)

        val number = requirement.pullRequestNumber ?: throw ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Pull request is not linked"
        )

        return repositoryClient.getPullRequest(projectId, requirement.repositoryId, number)
    }

    @Transactional
    fun createAssessment(
        projectId: UUID,
        recommendation: ReviewRecommendation,
        comment: String,
        actor: ReviewActor
    ): ReviewAssessment {

        requireReviewer(projectId, actor)

        val assessment = assessmentRepository.saveAndFlush(
            ReviewAssessment(
                projectId = projectId,
                expertId = actor.id,
                recommendation = recommendation,
                comment = comment.trim()
            )
        )

        eventPublisher.publish(assessment)
        notifyParticipants(
            projectId = projectId,
            actorId = actor.id,
            text = "Эксперт добавил новое заключение по проекту"
        )

        return assessment
    }

    @Transactional(readOnly = true)
    fun findAssessments(projectId: UUID, actor: ReviewActor, pageable: Pageable): Page<ReviewAssessment> {

        requireReadAccess(projectId, actor)

        return assessmentRepository.findAllByProjectIdOrderByCreatedAtDesc(projectId, pageable)
    }

    @Transactional(readOnly = true)
    fun countBlockingRequirements(projectId: UUID): Long {

        return requirementRepository
            .countByProjectIdAndMandatoryTrueAndStatusIn(
                projectId, setOf(RequirementStatus.OPEN, RequirementStatus.SUBMITTED)
            )
    }

    private fun getRequirement(projectId: UUID, requirementId: UUID): ReviewRequirement {

        return requirementRepository.findByIdAndProjectId(requirementId, projectId) ?: throw ResponseStatusException(
            HttpStatus.NOT_FOUND, "Requirement not found"
        )
    }

    private fun requireReadAccess(projectId: UUID, actor: ReviewActor): Set<ProjectPermission> {

        val permissions = accessClient.getPermissions(projectId)

        if (ProjectPermission.READ_PROJECT !in permissions) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found")
        }

        if (!actor.isReviewer && ProjectPermission.VIEW_MEMBERS !in permissions) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Review access denied")
        }

        return permissions
    }

    private fun requireReviewer(projectId: UUID, actor: ReviewActor) {
        requireReadAccess(projectId, actor)

        if (!actor.isReviewer) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Expert permission required")
        }

        if (projectClient.isLocked(projectId)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Project is temporarily locked")
        }
    }

    private fun requireVersion(requirement: ReviewRequirement, expectedVersion: Long) {
        if (requirement.version != expectedVersion) {
            throw conflict("Requirement has been modified")
        }
    }

    private fun requireSubmitted(requirement: ReviewRequirement) {
        if (requirement.status != RequirementStatus.SUBMITTED) {
            throw conflict("Requirement is not submitted")
        }
    }

    private fun requireComment(comment: String?) {
        if (comment.isNullOrBlank()) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Comment is required")
        }
    }

    private fun recordAction(requirement: ReviewRequirement, actorId: UUID, action: String, comment: String? = null) {

        actionRepository.save(
            RequirementAction(
                requirementId = requirement.id,
                actorId = actorId,
                action = action,
                comment = comment,
                pullRequestNumber =
                    requirement.pullRequestNumber
            )
        )
    }

    private fun conflict(message: String) =
        ResponseStatusException(HttpStatus.CONFLICT, message)

    private fun notifyParticipants(projectId: UUID, actorId: UUID, text: String) {
        val recipients = accessClient.findProjectParticipants(projectId) - actorId
        notificationEventPublisher.publishAll(recipients, text)
    }

}
