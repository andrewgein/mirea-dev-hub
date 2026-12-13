package ru.mirea.dev.hub.service

import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service

@Service
class TransferScheduler(
    private val processor: TransferProcessor
) {

    @Scheduled(fixedDelayString = "\${transfer.poll-interval-ms:1000}")
    fun process() {
        repeat(10) {
            if (!processor.processNext()) {
                return
            }
        }
    }

}
