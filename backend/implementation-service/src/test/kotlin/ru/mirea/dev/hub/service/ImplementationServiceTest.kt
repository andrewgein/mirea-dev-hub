package ru.mirea.dev.hub.service

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.client.AccessClient
import ru.mirea.dev.hub.client.ProjectClient
import ru.mirea.dev.hub.client.ReviewClient
import ru.mirea.dev.hub.contracts.ImplementationStatusChangedEvent
import ru.mirea.dev.hub.shared.notification.NotificationEventPublisher
import ru.mirea.dev.hub.model.*
import ru.mirea.dev.hub.repository.ImplementationRepository
import ru.mirea.dev.hub.repository.ImplementationTransitionRepository
import java.util.Optional
import java.util.UUID

class ImplementationServiceTest {
    private val implementations = mock(ImplementationRepository::class.java)
    private val transitions = mock(ImplementationTransitionRepository::class.java)
    private val access = mock(AccessClient::class.java)
    private val projects = mock(ProjectClient::class.java)
    private val events = mock(EventPublisher::class.java)
    private val reviews = mock(ReviewClient::class.java)
    private val notifications = mock(NotificationEventPublisher::class.java)
    private val service = ImplementationService(implementations, transitions, access, projects, reviews, notifications, events)
    private val projectId = UUID.randomUUID()
    private val editor = ImplementationActor(UUID.randomUUID(), setOf("STUDENT"))
    private val reviewer = ImplementationActor(UUID.randomUUID(), setOf("EXPERT"))

    @BeforeEach
    fun prepare() {
        `when`(access.getPermissions(projectId)).thenReturn(setOf(ProjectPermission.READ_PROJECT, ProjectPermission.EDIT_PROJECT))
        `when`(projects.getProject(projectId)).thenReturn(ProjectInfo(projectId, editor.id, "UNIVERSITY", "IN_DEVELOPMENT"))
        `when`(implementations.findById(projectId)).thenReturn(Optional.empty())
    }

    private fun existing(status: ImplementationStatus, version: Long = 3) {
        `when`(implementations.findById(projectId)).thenReturn(Optional.of(ProjectImplementation(projectId, status, version = version)))
    }

    private fun persist() {
        `when`(implementations.saveAndFlush(any(ProjectImplementation::class.java))).thenAnswer {
            val row = it.arguments[0] as ProjectImplementation
            ProjectImplementation(row.projectId, row.status, row.updatedAt, (row.version?.plus(1)) ?: 0)
        }
        `when`(transitions.saveAndFlush(any(ImplementationTransition::class.java))).thenAnswer {
            val row = it.arguments[0] as ImplementationTransition
            ImplementationTransition(UUID.randomUUID(), row.projectId, row.previousStatus, row.newStatus,
                row.changedBy, row.comment, row.implementationVersion, row.createdAt)
        }
    }

    private fun expectStatus(status: HttpStatus, operation: () -> Unit) {
        assertEquals(status, assertThrows(ResponseStatusException::class.java, operation).statusCode)
        verify(implementations, never()).saveAndFlush(any(ProjectImplementation::class.java))
        verifyNoInteractions(transitions, events, notifications)
    }

    @Test
    fun `implementation notifications go to other project participants only`() {
        persist()
        val recipient = UUID.randomUUID()
        `when`(access.findProjectParticipants(projectId)).thenReturn(setOf(editor.id, recipient))
        service.transition(projectId, ImplementationStatus.UNDER_REVIEW, null, null, editor)
        verify(notifications).publishAll(setOf(recipient), "Статус внедрения проекта изменён на «На рассмотрении»")
    }

    @Test
    fun `editor can submit first review and publish consistent audit metadata`() {
        persist()
        val result = service.transition(projectId, ImplementationStatus.UNDER_REVIEW, "  Please review  ", null, editor)
        assertEquals(ImplementationStatus.UNDER_REVIEW, result.status)
        assertEquals(0L, result.version)
        val row = mockingDetails(transitions).invocations.single().arguments[0] as ImplementationTransition
        val event = mockingDetails(events).invocations.single().arguments[0] as ImplementationStatusChangedEvent
        assertEquals("Please review", row.comment)
        assertEquals(editor.id, row.changedBy)
        assertEquals("NOT_REVIEWED", event.previousStatus)
        assertEquals("UNDER_REVIEW", event.status)
        assertEquals(result.version, event.version)
        assertEquals(projectId, event.projectId)
        assertEquals(editor.id, event.changedBy)
        assertEquals(row.createdAt, event.occurredAt)
    }

    @Test
    fun `reviewer can request changes with a comment`() {
        existing(ImplementationStatus.UNDER_REVIEW)
        persist()
        val result = service.transition(projectId, ImplementationStatus.CHANGES_REQUIRED, "Fix tests", 3, reviewer)
        assertEquals(ImplementationStatus.CHANGES_REQUIRED, result.status)
        assertEquals(4L, result.version)
    }

    @Test
    fun `admin is a reviewer`() {
        existing(ImplementationStatus.UNDER_REVIEW)
        persist()
        val admin = ImplementationActor(UUID.randomUUID(), setOf("ADMIN"))
        assertEquals(ImplementationStatus.READY_FOR_PILOT,
            service.transition(projectId, ImplementationStatus.READY_FOR_PILOT, null, 3, admin).status)
    }

    @Test
    fun `nonreviewer cannot approve a project`() {
        existing(ImplementationStatus.UNDER_REVIEW)
        expectStatus(HttpStatus.FORBIDDEN) {
            service.transition(projectId, ImplementationStatus.READY_FOR_PILOT, null, 3, editor)
        }
    }

    @Test
    fun `read only member cannot submit review`() {
        `when`(access.getPermissions(projectId)).thenReturn(setOf(ProjectPermission.READ_PROJECT))
        expectStatus(HttpStatus.FORBIDDEN) { service.transition(projectId, ImplementationStatus.UNDER_REVIEW, null, null, editor) }
    }

    @Test
    fun `missing read permission hides the project even from reviewers`() {
        `when`(access.getPermissions(projectId)).thenReturn(emptySet())
        expectStatus(HttpStatus.NOT_FOUND) { service.transition(projectId, ImplementationStatus.UNDER_REVIEW, null, null, reviewer) }
        verifyNoInteractions(projects, implementations)
    }

    @Test
    fun `transfer lock prevents implementation changes`() {
        `when`(projects.isLocked(projectId)).thenReturn(true)
        expectStatus(HttpStatus.CONFLICT) {
            service.transition(projectId, ImplementationStatus.UNDER_REVIEW, null, null, reviewer)
        }
        verifyNoInteractions(reviews)
    }

    @Test
    fun `stale version is rejected`() {
        existing(ImplementationStatus.UNDER_REVIEW)
        expectStatus(HttpStatus.CONFLICT) { service.transition(projectId, ImplementationStatus.READY_FOR_PILOT, null, 2, reviewer) }
    }

    @Test
    fun `first submission requires null expected version`() {
        expectStatus(HttpStatus.CONFLICT) { service.transition(projectId, ImplementationStatus.UNDER_REVIEW, null, 0, editor) }
    }

    @Test
    fun `changes required and rejection require nonblank comments`() {
        existing(ImplementationStatus.UNDER_REVIEW)
        for (target in listOf(ImplementationStatus.CHANGES_REQUIRED, ImplementationStatus.REJECTED)) {
            for (comment in listOf(null, "", "  ")) {
                expectStatus(HttpStatus.BAD_REQUEST) { service.transition(projectId, target, comment, 3, reviewer) }
            }
        }
    }

    @Test
    fun `terminal implementation cannot be reopened`() {
        existing(ImplementationStatus.IMPLEMENTED)
        expectStatus(HttpStatus.CONFLICT) { service.transition(projectId, ImplementationStatus.UNDER_REVIEW, null, 3, reviewer) }
    }

    @Test
    fun `private or archived projects cannot transition`() {
        for ((visibility, status) in listOf("PRIVATE" to "IN_DEVELOPMENT", "UNIVERSITY" to "ARCHIVED")) {
            `when`(projects.getProject(projectId)).thenReturn(ProjectInfo(projectId, editor.id, visibility, status))
            expectStatus(HttpStatus.CONFLICT) { service.transition(projectId, ImplementationStatus.UNDER_REVIEW, null, null, editor) }
        }
    }

    @Test
    fun `absent implementation is returned as null after read authorization`() {
        assertNull(service.findByProjectId(projectId))
        verify(access).getPermissions(projectId)
    }

    @Test
    fun `history requires view members permission for nonreviewers`() {
        val page = PageRequest.of(0, 20)
        val error = assertThrows(ResponseStatusException::class.java) { service.findHistory(projectId, editor, page) }
        assertEquals(HttpStatus.FORBIDDEN, error.statusCode)
        verifyNoInteractions(transitions)
    }

    @Test
    fun `unresolved mandatory requirements block every advancement stage`() {
        `when`(reviews.countBlockingRequirements(projectId)).thenReturn(2)
        for ((source, target) in listOf(
            ImplementationStatus.UNDER_REVIEW to ImplementationStatus.READY_FOR_PILOT,
            ImplementationStatus.READY_FOR_PILOT to ImplementationStatus.PILOT_IMPLEMENTATION,
            ImplementationStatus.PILOT_IMPLEMENTATION to ImplementationStatus.IMPLEMENTED
        )) {
            existing(source)
            expectStatus(HttpStatus.CONFLICT) { service.transition(projectId, target, null, 3, reviewer) }
        }
        verify(reviews, times(3)).countBlockingRequirements(projectId)
    }

    @Test
    fun `zero blockers permit every advancement stage`() {
        persist()
        for ((source, target) in listOf(
            ImplementationStatus.UNDER_REVIEW to ImplementationStatus.READY_FOR_PILOT,
            ImplementationStatus.READY_FOR_PILOT to ImplementationStatus.PILOT_IMPLEMENTATION,
            ImplementationStatus.PILOT_IMPLEMENTATION to ImplementationStatus.IMPLEMENTED
        )) {
            existing(source)
            assertEquals(target, service.transition(projectId, target, null, 3, reviewer).status)
        }
        verify(reviews, times(3)).countBlockingRequirements(projectId)
    }

    @Test
    fun `review outage blocks advancement without writes`() {
        existing(ImplementationStatus.UNDER_REVIEW)
        `when`(reviews.countBlockingRequirements(projectId)).thenThrow(ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE))
        expectStatus(HttpStatus.SERVICE_UNAVAILABLE) {
            service.transition(projectId, ImplementationStatus.READY_FOR_PILOT, null, 3, reviewer)
        }
    }

    @Test
    fun `submission does not depend on review service availability`() {
        persist()
        service.transition(projectId, ImplementationStatus.UNDER_REVIEW, null, null, editor)
        verifyNoInteractions(reviews)
    }

    @Test
    fun `reviewers and authorized members can read history`() {
        val page = PageRequest.of(0, 20)
        `when`(transitions.findAllByProjectIdOrderByImplementationVersionDesc(projectId, page)).thenReturn(Page.empty(page))
        assertTrue(service.findHistory(projectId, reviewer, page).isEmpty)
        `when`(access.getPermissions(projectId)).thenReturn(setOf(ProjectPermission.READ_PROJECT, ProjectPermission.VIEW_MEMBERS))
        assertTrue(service.findHistory(projectId, editor, page).isEmpty)
    }
}
