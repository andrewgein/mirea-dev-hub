package ru.mirea.dev.hub.repository

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.Lock
import ru.mirea.dev.hub.model.Project
import ru.mirea.dev.hub.model.ProjectStatus
import ru.mirea.dev.hub.model.ProjectType
import ru.mirea.dev.hub.model.ProjectVisibility
import java.util.UUID

interface ProjectRepository : JpaRepository<Project, UUID> {

    fun findAllByOwnerId(ownerId: UUID, pageable: Pageable): Page<Project>

    fun findAllByIdInAndOwnerIdNot(ids: Collection<UUID>, ownerId: UUID, pageable: Pageable): Page<Project>

    @Query(
        """
        SELECT p FROM Project p
        WHERE (
            :admin = true
            OR p.ownerId = :userId
            OR (
                :universityMember = true
                AND p.visibility = :visibility
            )
            OR (
                :expert = true
                AND p.visibility = :restrictedVisibility
            )
            OR p.id IN :memberProjectIds
        )
        AND (:type IS NULL OR p.type = :type)
        AND (:status IS NULL OR p.status = :status)
    """
    )
    fun findAllVisible(
        @Param("userId") userId: UUID,
        @Param("admin") admin: Boolean,
        @Param("universityMember") universityMember: Boolean,
        @Param("visibility") visibility: ProjectVisibility,
        @Param("expert") expert: Boolean,
        @Param("restrictedVisibility") restrictedVisibility: ProjectVisibility,
        @Param("type") type: ProjectType?,
        @Param("status") status: ProjectStatus?,
        @Param("memberProjectIds") memberProjectIds: Collection<UUID>,
        pageable: Pageable
    ): Page<Project>

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(""" SELECT p FROM Project p WHERE p.id = :id """)
    fun findByIdForUpdate(@Param("id") id: UUID): Project?
}
