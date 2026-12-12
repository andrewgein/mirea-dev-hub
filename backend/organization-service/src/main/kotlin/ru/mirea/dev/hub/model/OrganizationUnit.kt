package ru.mirea.dev.hub.model

import jakarta.persistence.*
import java.util.UUID

@Entity
@Table(name = "organization_units")
class OrganizationUnit(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    val type: OrganizationUnitType,

    @Column(nullable = false)
    var name: String,

    @Column(nullable = false)
    var code: String,

    @Column
    val parentId: UUID? = null
)
