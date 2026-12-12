package ru.mirea.dev.hub.repository

import org.springframework.data.jpa.repository.JpaRepository
import ru.mirea.dev.hub.model.OrganizationUnit
import ru.mirea.dev.hub.model.OrganizationUnitType
import java.util.UUID

interface OrganizationUnitRepository : JpaRepository<OrganizationUnit, UUID> {
    fun findAllByOrderByNameAsc(): List<OrganizationUnit>
    fun findAllByTypeOrderByNameAsc(type: OrganizationUnitType): List<OrganizationUnit>
    fun findAllByParentIdOrderByNameAsc(parentId: UUID): List<OrganizationUnit>
}
