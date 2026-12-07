package com.etzitomx.app.data.repository

import com.etzitomx.app.data.model.PhotoDto
import com.etzitomx.app.data.model.PhotoInsertDto
import com.etzitomx.app.data.remote.SupabaseClientProvider
import io.github.jan.supabase.SupabaseClient

class SupabasePhotoRepository(
    private val supabase: SupabaseClient = SupabaseClientProvider.client
) : PhotoRepository {

    override suspend fun getVisiblePhotos(userId: String): List<PhotoDto> {
        require(userId.isNotBlank()) { "El ID de usuario es obligatorio." }

        return supabase.postgrest["photos"]
            .select {
                filter {
                    eq("user_id", userId)
                    eq("is_visible", true)
                }
                limit(count = 30)
            }
            .decodeList<PhotoDto>()
    }

    override suspend fun registerPhoto(
        userId: String,
        storagePath: String,
        caption: String,
        sortOrder: Int
    ): PhotoDto {
        require(userId.isNotBlank()) { "El ID de usuario es obligatorio." }
        require(storagePath.isNotBlank()) { "La ruta de la fotografía es obligatoria." }
        require(caption.length <= 200) { "El texto de la fotografía no puede superar 200 caracteres." }

        return supabase.postgrest["photos"].insert(
            PhotoInsertDto(
                userId = userId,
                storagePath = storagePath,
                caption = caption.trim(),
                sortOrder = sortOrder.coerceAtLeast(0),
                isVisible = true
            )
        ).decodeSingle<PhotoDto>()
    }

    override suspend fun hidePhoto(userId: String, photoId: String) {
        require(userId.isNotBlank()) { "El ID de usuario es obligatorio." }
        require(photoId.isNotBlank()) { "El ID de la fotografía es obligatorio." }

        supabase.postgrest["photos"].update(
            mapOf("is_visible" to false)
        ) {
            filter {
                eq("id", photoId)
                eq("user_id", userId)
            }
        }
    }
}
