package ru.mirea.dev.hub.service

import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service

@Service
class GiteaAccountScheduler(
    private val accountService: GiteaAccountService
) {
    @Scheduled(fixedDelayString = "\${repository.account-sync.poll-interval-ms:1000}")
    fun synchronize() {
        repeat(10) {
            if (!accountService.synchronizeNext()) {
                return
            }
        }
    }

}
