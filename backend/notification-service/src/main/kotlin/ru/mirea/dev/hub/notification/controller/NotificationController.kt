package ru.mirea.dev.hub.controller

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.data.domain.PageRequest
import org.springframework.data.web.PagedModel
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.*
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.controller.dto.NotificationResponse
import ru.mirea.dev.hub.service.NotificationService
import java.util.UUID

@RestController
@RequestMapping("/api/notifications")
class NotificationController(private val service: NotificationService) {
    @GetMapping
    fun findAll(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestParam(defaultValue = "false") unreadOnly: Boolean,
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) size: Int
    ): PagedModel<NotificationResponse> = PagedModel(
        service.findAll(recipientId(jwt), unreadOnly, PageRequest.of(page, size)).map(NotificationResponse::from)
    )

    @GetMapping("/unread-count")
    fun countUnread(@AuthenticationPrincipal jwt: Jwt): Map<String, Long> =
        mapOf("count" to service.countUnread(recipientId(jwt)))

    @PatchMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun markAsRead(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: UUID) {
        service.markAsRead(recipientId(jwt), id)
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun markAllAsRead(@AuthenticationPrincipal jwt: Jwt) {
        service.markAllAsRead(recipientId(jwt))
    }

    private fun recipientId(jwt: Jwt): UUID {
        val subject = jwt.subject ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "User identity required")
        return try {
            UUID.fromString(subject)
        } catch (exception: IllegalArgumentException) {
            throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid user identity")
        }
    }
}
