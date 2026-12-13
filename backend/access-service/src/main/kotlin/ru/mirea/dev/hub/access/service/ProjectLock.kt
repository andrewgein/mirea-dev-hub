package ru.mirea.dev.hub.service

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.ResultSetExtractor
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class ProjectLock(
    private val jdbcTemplate: JdbcTemplate
) {

    @Transactional(propagation = Propagation.MANDATORY)
    fun lock(projectId: UUID) {
        jdbcTemplate.query(
            """
            SELECT pg_advisory_xact_lock(
                hashtextextended(?, 0)
            )
            """.trimIndent(),
            ResultSetExtractor { Unit },
            projectId.toString()
        )
    }
}
