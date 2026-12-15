package ru.mirea.dev.hub.auth.repository

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import ru.mirea.dev.hub.auth.model.Account
import java.util.UUID

interface AccountRepository : JpaRepository<Account, UUID> {
    fun findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCase(username: String, email: String, pageable: Pageable): Page<Account>

    fun findByUsername(username: String): Account?
    fun findByEmail(email: String): Account?
    fun existsByUsername(username: String): Boolean
    fun existsByEmail(email: String): Boolean
}
