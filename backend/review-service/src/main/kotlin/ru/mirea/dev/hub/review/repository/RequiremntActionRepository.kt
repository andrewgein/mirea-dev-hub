package ru.mirea.dev.hub.repository

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import ru.mirea.dev.hub.model.RequirementAction
import java.util.UUID

interface RequirementActionRepository : JpaRepository<RequirementAction, UUID> {

    fun findAllByRequirementIdOrderByCreatedAtDesc(requirementId: UUID, pageable: Pageable): Page<RequirementAction>

}
