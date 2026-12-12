package ru.mirea.dev.hub.service

import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.model.OrganizationUnit
import ru.mirea.dev.hub.model.OrganizationUnitType
import ru.mirea.dev.hub.repository.OrganizationUnitRepository
import java.util.UUID

@Service
class OrganizationService(
    private val organizationUnitRepository: OrganizationUnitRepository
) {

    @Transactional(readOnly = true)
    fun findAll(type: OrganizationUnitType? = null): List<OrganizationUnit> {
        return if (type == null) {
            organizationUnitRepository.findAllByOrderByNameAsc()
        } else {
            organizationUnitRepository.findAllByTypeOrderByNameAsc(type)
        }
    }

    @Transactional(readOnly = true)
    fun findById(id: UUID): OrganizationUnit {
        return organizationUnitRepository.findById(id).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown organization unit")
        }
    }

    @Transactional(readOnly = true)
    fun findChildren(parentId: UUID): List<OrganizationUnit> {
        findById(parentId)
        return organizationUnitRepository.findAllByParentIdOrderByNameAsc(parentId)
    }

    @Transactional
    fun create(type: OrganizationUnitType, name: String, code: String, parentId: UUID?): OrganizationUnit {
        val parent = parentId?.let { findById(it) }
        validateParent(type, parent)
        return try {
            organizationUnitRepository.saveAndFlush(
                OrganizationUnit(
                    type = type,
                    name = name.trim(),
                    code = code.trim(),
                    parentId = parentId
                )
            )
        } catch (exception: DataIntegrityViolationException) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Organization unit already exists")
        }
    }

    @Transactional
    fun update(id: UUID, name: String, code: String): OrganizationUnit {
        val unit = findById(id)
        unit.name = name.trim()
        unit.code = code.trim()

        try {
            organizationUnitRepository.flush()
        } catch (exception: DataIntegrityViolationException) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Organization unit already exists")
        }

        return unit
    }

    private fun validateParent(type: OrganizationUnitType, parent: OrganizationUnit?) {

        val allowedParentTypes = when (type) {
            OrganizationUnitType.UNIVERSITY -> emptySet()
            OrganizationUnitType.INSTITUTE -> setOf(OrganizationUnitType.UNIVERSITY)
            OrganizationUnitType.DEPARTMENT -> setOf(OrganizationUnitType.UNIVERSITY, OrganizationUnitType.INSTITUTE)

            OrganizationUnitType.ACADEMIC_GROUP -> setOf(
                OrganizationUnitType.INSTITUTE,
                OrganizationUnitType.DEPARTMENT
            )

            OrganizationUnitType.ADMINISTRATIVE_UNIT -> setOf(
                OrganizationUnitType.UNIVERSITY,
                OrganizationUnitType.INSTITUTE,
                OrganizationUnitType.DEPARTMENT,
                OrganizationUnitType.ADMINISTRATIVE_UNIT
            )
        }

        val valid = if (type == OrganizationUnitType.UNIVERSITY) {
            parent == null
        } else {
            parent != null && parent.type in allowedParentTypes
        }

        if (!valid) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid parent organization unit")
        }
    }
}
