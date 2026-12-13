package ru.mirea.dev.hub.repository

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import ru.mirea.dev.hub.model.ImplementationTransition
import java.util.UUID

interface ImplementationTransitionRepository : JpaRepository<ImplementationTransition, UUID> {

    fun findAllByProjectIdOrderByImplementationVersionDesc(
        projectId: UUID,
        pageable: Pageable
    ): Page<ImplementationTransition>

}
