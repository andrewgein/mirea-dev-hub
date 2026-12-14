package ru.mirea.dev.hub.controller

import jakarta.validation.Valid
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort
import org.springframework.data.web.PageableDefault
import org.springframework.data.web.PagedModel
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.*
import ru.mirea.dev.hub.controller.dto.*
import ru.mirea.dev.hub.model.TransferActor
import ru.mirea.dev.hub.service.TransferService
import java.util.UUID

@RestController
@RequestMapping("/api/transfers")
class TransferController(
    private val transferService: TransferService
) {

    @GetMapping
    fun getAll(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestParam(required = false) projectId: UUID?,
        @RequestParam(defaultValue = "false") requesterOnly: Boolean,
        @PageableDefault(size = 20, sort = ["createdAt", "id"], direction = Sort.Direction.DESC) pageable: Pageable
    ): PagedModel<TransferResponse> {

        return PagedModel(
            transferService.findAll(jwt.toActor(), pageable, projectId, requesterOnly).map {
                TransferResponse.from(it)
            }
        )
    }

    @GetMapping("/{id}")
    fun getById(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable id: UUID
    ): TransferResponse {

        return TransferResponse.from(transferService.findById(id, jwt.toActor()))
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @AuthenticationPrincipal jwt: Jwt,
        @Valid @RequestBody request: CreateTransferRequest
    ): TransferResponse {

        return TransferResponse.from(
            transferService.create(
                projectId = request.projectId,
                motivation = request.motivation,
                actor = jwt.toActor()
            )
        )
    }

    @PostMapping("/{id}/decisions")
    fun decide(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable id: UUID,
        @Valid @RequestBody request: TransferDecisionRequest
    ): TransferResponse {

        return TransferResponse.from(
            transferService.decide(
                id = id,
                decision = request.decision,
                comment = request.comment,
                actor = jwt.toActor()
            )
        )
    }

    private fun Jwt.toActor(): TransferActor =
        TransferActor(
            id = UUID.fromString(subject),
            roles = getClaimAsStringList("roles")?.toSet() ?: emptySet()
        )

}
