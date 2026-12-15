package ru.mirea.dev.hub.auth.controller

import jakarta.validation.Valid
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.data.web.PagedModel
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.bind.annotation.*
import ru.mirea.dev.hub.auth.controller.dto.AccountResponse
import ru.mirea.dev.hub.auth.controller.dto.UpdateRolesRequest
import ru.mirea.dev.hub.auth.service.AccountService
import java.util.UUID

@RestController
@RequestMapping("/api/auth/admin/accounts")
class AdminController(
    private val accountService: AccountService
) {

    @GetMapping
    fun getAccounts(
        @RequestParam(defaultValue = "") q: String,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): PagedModel<AccountResponse> {
        if (page < 0 || size !in 1..100 || q.length > 255) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid account search parameters")
        }
        val pageable = PageRequest.of(page, size, Sort.by("username", "id"))
        return PagedModel(accountService.findAccounts(q, pageable).map { AccountResponse.from(it) })
    }

    @GetMapping("/{id}")
    fun getAccount(@PathVariable id: UUID): AccountResponse =
        AccountResponse.from(accountService.findById(id))

    @PutMapping("/{id}/roles")
    fun updateRoles(@PathVariable id: UUID, @Valid @RequestBody request: UpdateRolesRequest): AccountResponse =
        AccountResponse.from(accountService.updateRoles(id, request.roles))
}
