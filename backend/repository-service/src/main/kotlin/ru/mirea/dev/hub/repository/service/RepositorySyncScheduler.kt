package ru.mirea.dev.hub.service

import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service

@Service
class RepositorySyncScheduler(
    private val syncService: RepositorySyncService
) {

    @Scheduled(fixedDelayString = "\${repository.sync.poll-interval-ms:1000}")
    fun synchronize() {
        repeat(10) {
            if (!syncService.synchronizeNext()) {
                return
            }
        }
    }
}
