package ru.mirea.dev.hub.controller

import jakarta.validation.Valid
import org.springframework.data.domain.Pageable
import org.springframework.data.web.PageableDefault
import org.springframework.data.web.PagedModel
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.*
import ru.mirea.dev.hub.controller.dto.*
import ru.mirea.dev.hub.model.ReviewActor
import ru.mirea.dev.hub.service.ReviewService
import java.util.UUID

@RestController
@RequestMapping("/api/review/projects/{projectId}")
class ReviewController(
    private val reviewService: ReviewService
) {

    @GetMapping("/requirements")
    fun getRequirements(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @PageableDefault(size = 20) pageable: Pageable
    ): PagedModel<RequirementResponse> {

        return PagedModel(
            reviewService.findRequirements(projectId, jwt.toActor(), pageable).map {
                RequirementResponse.from(it)
            }
        )
    }

    @GetMapping("/requirements/progress")
    fun requirementProgress(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID
    ): Map<String, Long> = reviewService.requirementProgress(projectId, jwt.toActor())

    @GetMapping("/requirements/{requirementId}")
    fun getRequirement(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @PathVariable requirementId: UUID
    ): RequirementResponse {
        return RequirementResponse.from(
            reviewService.findRequirement(projectId, requirementId, jwt.toActor())
        )
    }

    @PostMapping("/requirements")
    @ResponseStatus(HttpStatus.CREATED)
    fun createRequirement(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @Valid @RequestBody request: CreateRequirementRequest
    ): RequirementResponse {
        return RequirementResponse.from(
            reviewService.createRequirement(
                projectId = projectId,
                repositoryId = request.repositoryId,
                title = request.title,
                description = request.description,
                mandatory = request.mandatory,
                actor = jwt.toActor()
            )
        )
    }

    @PostMapping("/requirements/{requirementId}/submissions")
    fun submit(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @PathVariable requirementId: UUID,
        @Valid @RequestBody request: SubmitRequirementRequest
    ): RequirementResponse {

        return RequirementResponse.from(
            reviewService.submit(
                projectId = projectId,
                requirementId = requirementId,
                branch = request.branch,
                commitSha = request.commitSha,
                comment = request.comment,
                expectedVersion = request.expectedVersion,
                actor = jwt.toActor()
            )
        )
    }

    @DeleteMapping("/requirements/{requirementId}/submissions")
    fun withdrawSubmission(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @PathVariable requirementId: UUID,
        @RequestParam expectedVersion: Long
    ): RequirementResponse = RequirementResponse.from(
        reviewService.withdrawSubmission(projectId, requirementId, expectedVersion, jwt.toActor())
    )

    @PostMapping("/requirements/{requirementId}/decisions")
    fun decide(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @PathVariable requirementId: UUID,
        @Valid @RequestBody request: RequirementDecisionRequest
    ): RequirementResponse {

        return RequirementResponse.from(
            reviewService.decide(
                projectId = projectId,
                requirementId = requirementId,
                decision = request.decision,
                comment = request.comment,
                expectedVersion = request.expectedVersion,
                actor = jwt.toActor()
            )
        )
    }

    @GetMapping("/requirements/{requirementId}/history")
    fun getHistory(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @PathVariable requirementId: UUID,
        @PageableDefault(size = 20) pageable: Pageable
    ): PagedModel<RequirementActionResponse> {

        return PagedModel(
            reviewService.findHistory(projectId, requirementId, jwt.toActor(), pageable).map {
                RequirementActionResponse.from(it)
            }
        )
    }

    @GetMapping("/requirements/{requirementId}/pull-request")
    fun getPullRequest(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @PathVariable requirementId: UUID
    ) = reviewService.getSubmittedPullRequest(projectId, requirementId, jwt.toActor()).let {
        mapOf(
            "number" to it.number,
            "title" to it.title,
            "state" to it.state,
            "merged" to it.merged,
            "headRef" to it.headRef,
            "baseRef" to it.baseRef
        )
    }

    @GetMapping("/assessments")
    fun getAssessments(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @PageableDefault(size = 20) pageable: Pageable
    ): PagedModel<AssessmentResponse> {

        return PagedModel(
            reviewService.findAssessments(projectId, jwt.toActor(), pageable).map {
                AssessmentResponse.from(it)
            }
        )
    }

    @PostMapping("/assessments")
    @ResponseStatus(HttpStatus.CREATED)
    fun createAssessment(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @Valid @RequestBody request: CreateAssessmentRequest
    ): AssessmentResponse {

        return AssessmentResponse.from(
            reviewService.createAssessment(
                projectId = projectId,
                recommendation = request.recommendation,
                comment = request.comment,
                actor = jwt.toActor()
            )
        )
    }

    private fun Jwt.toActor(): ReviewActor =
        ReviewActor(
            id = UUID.fromString(subject),
            roles = getClaimAsStringList("roles")?.toSet() ?: emptySet()
        )

}
