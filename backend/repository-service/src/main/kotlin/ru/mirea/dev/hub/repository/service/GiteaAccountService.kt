package ru.mirea.dev.hub.service

import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.client.GiteaClient
import ru.mirea.dev.hub.config.GiteaProperties
import ru.mirea.dev.hub.model.GiteaAccount
import ru.mirea.dev.hub.repository.GiteaAccountRepository
import java.security.SecureRandom
import java.time.Instant
import java.util.Base64
import java.util.UUID

@Service
class GiteaAccountService(
    private val accountRepository: GiteaAccountRepository,
    private val giteaClient: GiteaClient,
    private val properties: GiteaProperties
) {

    private val logger = LoggerFactory.getLogger(GiteaAccountService::class.java)
    private val secureRandom = SecureRandom()

    @Transactional
    fun register(userId: UUID, username: String) {
        require(!username.equals(properties.adminUsername, ignoreCase = true))
        accountRepository.insertIfAbsent(userId, username)
        val account = accountRepository.findById(userId).orElseThrow()
        check(account.giteaUsername == username)
    }

    @Transactional
    fun synchronizeNext(): Boolean {
        val account = accountRepository.findNextPending() ?: return false
        try {
            val email = "${account.userId}@accounts.devhub.invalid"
            val existing = giteaClient.findUser(account.giteaUsername)
            val user = if (existing == null) {
                giteaClient.createUser(
                    username = account.giteaUsername,
                    email = email,
                    password = generatePassword()
                )
            } else {
                giteaClient.getUserAs(account.giteaUsername)
            }

            check(!user.isAdmin)
            check(user.login.equals(account.giteaUsername, ignoreCase = true))
            check(user.email.equals(email, ignoreCase = true)) {
                "Gitea account ownership conflict"
            }

            account.giteaUserId = user.id
            logger.info("Git account provisioned for user {}", account.userId)
        } catch (exception: Exception) {
            account.nextSyncAt = Instant.now().plusSeconds(30)
            logger.warn("Git account provisioning failed: {}, {}", account.userId, exception.javaClass.simpleName)
        }

        return true
    }

    @Transactional(readOnly = true)
    fun findReady(userId: UUID): GiteaAccount {
        val account = accountRepository.findById(userId).orElseThrow {
            ResponseStatusException(HttpStatus.CONFLICT, "Git account is not ready")
        }

        if (account.giteaUserId == null) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Git account is not ready")
        }

        return account
    }

    @Transactional
    fun rotateGitPassword(userId: UUID): String {
        val account = accountRepository.findByIdForUpdate(userId) ?: throw ResponseStatusException(
            HttpStatus.CONFLICT,
            "Git account is not ready"
        )

        val remote = giteaClient.getUserAs(account.giteaUsername)

        check(account.giteaUserId != null)
        check(remote.id == account.giteaUserId)
        check(!remote.isAdmin)

        val password = generatePassword()

        giteaClient.updatePassword(username = account.giteaUsername, password = password)

        return password
    }

    private fun generatePassword(): String {
        val bytes = ByteArray(32)
        secureRandom.nextBytes(bytes)

        return "Aa1!" + Base64
            .getUrlEncoder()
            .withoutPadding()
            .encodeToString(bytes)
    }

}
