package ru.mirea.dev.hub.controller.dto

import ru.mirea.dev.hub.model.OrganizationUnit
import ru.mirea.dev.hub.model.OrganizationUnitType
import java.util.UUID

data class OrganizationUnitResponse(
    val id: UUID,
    val type: OrganizationUnitType,
    val name: String,
    val code: String,
    val parentId: UUID?
) {
    companion object {
        fun from(unit: OrganizationUnit) =
            OrganizationUnitResponse(
                id = requireNotNull(unit.id),
                type = unit.type,
                name = unit.name,
                code = unit.code,
                parentId = unit.parentId
            )
    }
}
