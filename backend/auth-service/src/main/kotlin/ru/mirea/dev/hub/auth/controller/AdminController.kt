package ru.mirea.dev.hub.auth.controller

import jakarta.validation.Valid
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

    @GetMapping("/{id}")
    fun getAccount(@PathVariable id: UUID): AccountResponse =
        AccountResponse.from(accountService.findById(id))

    @PutMapping("/{id}/roles")
    fun updateRoles(@PathVariable id: UUID, @Valid @RequestBody request: UpdateRolesRequest): AccountResponse =
        AccountResponse.from(accountService.updateRoles(id, request.roles))
}
