package ru.mirea.dev.hub.profile.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import ru.mirea.dev.hub.profile.model.Profile
import java.time.Instant
import java.util.UUID

interface ProfileRepository : JpaRepository<Profile, UUID> {

    fun findByUsername(username: String): Profile?

    @Modifying
    @Query( value = """
            INSERT INTO profiles (
                id,
                username,
                created_at,
                updated_at
            )
            VALUES (
                :id,
                :username,
                :createdAt,
                :createdAt
            )
            ON CONFLICT (id) DO NOTHING
        """, nativeQuery = true)
    fun insertIfAbsent(@Param("id") id: UUID, @Param("username") username: String, @Param("createdAt") createdAt: Instant): Int

}
