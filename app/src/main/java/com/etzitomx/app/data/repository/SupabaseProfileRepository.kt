package com.etzitomx.app.data.repository

import com.etzitomx.app.data.model.ProfileDto
import com.etzitomx.app.data.model.ProfileUpdateDto
import com.etzitomx.app.data.remote.SupabaseClientProvider
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from

class SupabaseProfileRepository(
    private val supabase: SupabaseClient = SupabaseClientProvider.client
) : ProfileRepository {

    override suspend fun getProfile(userId: String): ProfileDto? {
        require(userId.isNotBlank()) { "El ID de usuario es obligatorio." }

        return supabase.postgrest["profiles"]
            .select {
                filter { eq("id", userId) }
                limit(count = 1)
            }
            .decodeList<ProfileDto>()
            .firstOrNull()
    }

    override suspend fun getDiscoverableProfiles(
        currentUserId: String,
        limit: Int
    ): List<ProfileDto> {
        require(currentUserId.isNotBlank()) { "El ID del usuario actual es obligatorio." }
        val safeLimit = limit.coerceIn(1, 50)

        return supabase.postgrest["profiles"]
            .select {
                filter {
                    eq("is_discoverable", true)
                    neq("id", currentUserId)
                }
                limit(count = safeLimit)
            }
            .decodeList<ProfileDto>()
    }

    override suspend fun updateProfile(
        userId: String,
        username: String?,
        displayName: String,
        bio: String,
        isDiscoverable: Boolean
    ) {
        require(userId.isNotBlank()) { "El ID de usuario es obligatorio." }
        require(displayName.length <= 60) { "El nombre no puede superar 60 caracteres." }
        require(bio.length <= 500) { "La descripción no puede superar 500 caracteres." }

        supabase.postgrest["profiles"].update(
            ProfileUpdateDto(
                username = username,
                displayName = displayName.trim(),
                bio = bio.trim(),
                isDiscoverable = isDiscoverable
            )
        ) {
            filter { eq("id", userId) }
        }
    }
}
