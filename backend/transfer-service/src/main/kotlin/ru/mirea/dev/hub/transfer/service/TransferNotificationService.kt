package ru.mirea.dev.hub.service

import org.springframework.stereotype.Service
import ru.mirea.dev.hub.shared.notification.NotificationEventPublisher
import ru.mirea.dev.hub.model.ProjectTransfer
import ru.mirea.dev.hub.model.TransferStatus

@Service
class TransferNotificationService(
    private val notificationEventPublisher: NotificationEventPublisher
) {

    fun publish(transfer: ProjectTransfer) {
        val text = when (transfer.status) {
            TransferStatus.PENDING -> "Поступила новая заявка на продолжение вашего проекта"
            TransferStatus.APPROVED -> "Ваша заявка на передачу проекта одобрена"
            TransferStatus.REJECTED -> "Ваша заявка на передачу проекта отклонена"
            TransferStatus.CANCELLED -> "Заявка на передачу вашего проекта отменена"
            TransferStatus.COMPLETED -> "Передача проекта успешно завершена"
            TransferStatus.FAILED -> "Не удалось выполнить передачу проекта"
        }

        val recipients = when (transfer.status) {
            TransferStatus.PENDING, TransferStatus.CANCELLED -> setOf(transfer.previousOwnerId)
            TransferStatus.APPROVED, TransferStatus.REJECTED -> setOf(transfer.requesterId)
            TransferStatus.COMPLETED, TransferStatus.FAILED -> setOf(
                transfer.previousOwnerId,
                transfer.requesterId
            )
        }

        notificationEventPublisher.publishAll(recipients, text)
    }
}
