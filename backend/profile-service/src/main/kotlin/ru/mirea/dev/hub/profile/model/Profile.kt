package ru.mirea.dev.hub.profile.model

import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "profiles")
class Profile(

    @Id
    val id: UUID,

    @Column(nullable = false)
    val username: String,

    @Column
    var firstName: String? = null,

    @Column
    var lastName: String? = null,

    @Column
    var middleName: String? = null,

    @Column
    var bio: String? = null,

    @Column
    val createdAt: Instant = Instant.now(),

    @Column
    var updatedAt: Instant = Instant.now()

)
