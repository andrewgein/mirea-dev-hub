package ru.mirea.dev.hub.auth.service

import org.springframework.security.core.userdetails.User
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.mirea.dev.hub.auth.repository.AccountRepository
import java.util.Locale

@Service
class AccountDetailsService(
    private val accountRepository: AccountRepository
) : UserDetailsService {

    @Transactional(readOnly = true)
    override fun loadUserByUsername(login: String): UserDetails {

        val normalizedLogin = login.trim().lowercase(Locale.ROOT)

        val account = (
            if ("@" in normalizedLogin) {
                accountRepository.findByEmail(normalizedLogin)
            } else {
                accountRepository.findByUsername(normalizedLogin)
            }
        ) ?: throw UsernameNotFoundException("Account not found")

        return User.builder()
            .username(requireNotNull(account.id).toString())
            .password(account.passwordHash)
            .roles(*account.roles.map { it.name }.toTypedArray())
            .disabled(!account.enabled)
            .build()
    }
}
