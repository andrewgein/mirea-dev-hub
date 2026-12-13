package ru.mirea.dev.hub.repository

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
class WebhookDeliveryRepository(
    private val jdbcTemplate: JdbcTemplate
) {
    fun insertIfAbsent(deliveryId: UUID): Boolean {
        return jdbcTemplate.update(
            """INSERT INTO webhook_deliveries (delivery_id) VALUES (?)
                ON CONFLICT (delivery_id) DO NOTHING
            """.trimIndent(), deliveryId
        ) > 0
    }
}
