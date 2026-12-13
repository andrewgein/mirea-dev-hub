package ru.mirea.dev.hub.repository

import org.springframework.data.jpa.repository.JpaRepository
import ru.mirea.dev.hub.model.ProjectImplementation
import java.util.UUID

interface ImplementationRepository : JpaRepository<ProjectImplementation, UUID>
