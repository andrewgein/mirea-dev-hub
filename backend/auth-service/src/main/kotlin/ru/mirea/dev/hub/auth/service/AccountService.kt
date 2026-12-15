package ru.mirea.dev.hub.auth.service

import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.auth.config.AuthProperties
import ru.mirea.dev.hub.auth.model.Account
import ru.mirea.dev.hub.auth.model.Role
import ru.mirea.dev.hub.auth.model.OutboxEvent
import ru.mirea.dev.hub.auth.repository.AccountRepository
import ru.mirea.dev.hub.auth.repository.OutboxRepository
import ru.mirea.dev.hub.contracts.AccountRegisteredEvent
import java.time.Instant
import java.util.Locale
import java.util.UUID

@Service
class AccountService(
    private val accountRepository: AccountRepository,
    private val passwordEncoder: PasswordEncoder,
    private val authProperties: AuthProperties,
    private val outboxRepository: OutboxRepository,
    private val objectMapper: ObjectMapper
) {

    @Transactional
    fun register(username: String, email: String, password: String): Account {
        if (!authProperties.registrationEnabled) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "Registration is disabled")
        }

        val normalizedUsername = username.lowercase(Locale.ROOT)
        val normalizedEmail = email.trim().lowercase(Locale.ROOT)

        if (password.toByteArray(Charsets.UTF_8).size > 72) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Password exceeds 72 bytes")
        }

        if (accountRepository.existsByUsername(normalizedUsername)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Username already exists")
        }

        if (accountRepository.existsByEmail(normalizedEmail)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Email already exists")
        }

        val account = Account(
            username = normalizedUsername,
            email = normalizedEmail,
            passwordHash = passwordEncoder.encode(password)
        )

        val savedAccount = try {
            accountRepository.saveAndFlush(account)
        } catch (exception: DataIntegrityViolationException) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Account could not be created")
        }

        val event = AccountRegisteredEvent(
            accountId = requireNotNull(savedAccount.id),
            username = savedAccount.username,
            eventId = UUID.randomUUID(),
            occurredAt = Instant.now()
        )

        outboxRepository.save(
            OutboxEvent(
                id = event.eventId,
                aggregateId = event.accountId,
                topic = "auth.account-registered.v1",
                payload = objectMapper.writeValueAsString(event)
            )
        )

        return savedAccount
    }

    @Transactional(readOnly = true)
    fun findAccounts(query: String, pageable: Pageable): Page<Account> {
        val q = query.trim()
        return if (q.isEmpty()) accountRepository.findAll(pageable)
        else accountRepository.findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCase(q, q, pageable)
    }

    @Transactional(readOnly = true)
    fun findById(id: UUID): Account = accountRepository.findById(id).orElseThrow {
        ResponseStatusException( HttpStatus.NOT_FOUND, "Account not found")
    }

    @Transactional
    fun updateRoles(id: UUID, roles: Set<Role>): Account {
        val account = findById(id)
        account.roles.clear()
        account.roles.addAll(roles)
        account.roles.add(Role.USER)
        return account
    }
}
