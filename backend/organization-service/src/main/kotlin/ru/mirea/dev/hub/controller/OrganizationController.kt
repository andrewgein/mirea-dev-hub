package ru.mirea.dev.hub.controller

import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import ru.mirea.dev.hub.controller.dto.CreateOrganizationUnitRequest
import ru.mirea.dev.hub.controller.dto.UpdateOrganizationUnitRequest
import ru.mirea.dev.hub.controller.dto.OrganizationUnitResponse
import ru.mirea.dev.hub.model.OrganizationUnitType
import ru.mirea.dev.hub.service.OrganizationService
import java.util.UUID

@RestController
@RequestMapping("/api/organization/units")
class OrganizationController(
    private val organizationService: OrganizationService
) {

    @GetMapping
    fun getAll(@RequestParam(required = false) type: OrganizationUnitType?): List<OrganizationUnitResponse> {
        return organizationService.findAll(type)
            .map { OrganizationUnitResponse.from(it) }
    }

    @GetMapping("/{id}")
    fun getById(@PathVariable id: UUID): OrganizationUnitResponse {
        return OrganizationUnitResponse.from(organizationService.findById(id))
    }

    @GetMapping("/{id}/children")
    fun getChildren(@PathVariable id: UUID): List<OrganizationUnitResponse> {

        return organizationService.findChildren(id)
            .map { OrganizationUnitResponse.from(it) }
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@Valid @RequestBody request: CreateOrganizationUnitRequest): OrganizationUnitResponse {
        return OrganizationUnitResponse.from(
            organizationService.create(
                type = request.type,
                name = request.name,
                code = request.code,
                parentId = request.parentId
            )
        )
    }

    @PutMapping("/{id}")
    fun update(@PathVariable id: UUID, @Valid @RequestBody request: UpdateOrganizationUnitRequest): OrganizationUnitResponse {
        return OrganizationUnitResponse.from(
            organizationService.update(
                id = id,
                name = request.name,
                code = request.code
            )
        )
    }
}
