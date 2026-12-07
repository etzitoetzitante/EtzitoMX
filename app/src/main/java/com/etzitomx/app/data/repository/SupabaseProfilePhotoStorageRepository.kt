package com.etzitomx.app.data.repository

import com.etzitomx.app.data.model.UploadedProfilePhoto
import com.etzitomx.app.data.remote.SupabaseClientProvider
import io.github.jan.supabase.SupabaseClient
import kotlin.time.Duration.Companion.minutes
import java.util.UUID

/**
 * Uploads profile images to the private Supabase Storage bucket.
 *
 * The path is always scoped to the authenticated user's UUID:
 * <user-id>/<random-file-name>.<extension>
 *
 * Storage RLS must enforce that the first path segment matches auth.uid().
 */
class SupabaseProfilePhotoStorageRepository(
    private val supabase: SupabaseClient = SupabaseClientProvider.client
) : ProfilePhotoStorageRepository {

    override suspend fun uploadProfilePhoto(
        userId: String,
        imageBytes: ByteArray,
        fileExtension: String
    ): UploadedProfilePhoto {
        require(userId.isNotBlank()) { "El ID del usuario es obligatorio." }
        val authenticatedUserId = supabase.gotrue.currentSessionOrNull()?.user?.id
            ?: throw IllegalStateException("Inicia sesión para subir fotografías.")
        require(authenticatedUserId == userId) {
            "No puedes subir fotografías a la carpeta de otra cuenta."
        }
        require(imageBytes.isNotEmpty()) { "La fotografía está vacía." }
        require(imageBytes.size <= MAX_IMAGE_BYTES) {
            "La fotografía no puede superar los 10 MB."
        }

        val safeExtension = fileExtension.lowercase().removePrefix(".")
        require(safeExtension in ALLOWED_EXTENSIONS) {
            "Formato no permitido. Usa JPG, PNG o WebP."
        }

        val storagePath = "$userId/${UUID.randomUUID()}.$safeExtension"

        supabase.storage.from(BUCKET_NAME).upload(
            path = storagePath,
            data = imageBytes
        ) {
            upsert = false
        }

        val signedUrl = supabase.storage.from(BUCKET_NAME)
            .createSignedUrl(path = storagePath, expiresIn = SIGNED_URL_DURATION)

        return UploadedProfilePhoto(
            storagePath = storagePath,
            signedUrl = signedUrl
        )
    }

    override suspend fun deletePhotoObject(userId: String, storagePath: String) {
        val authenticatedUserId = supabase.gotrue.currentSessionOrNull()?.user?.id
            ?: throw IllegalStateException("Inicia sesión para eliminar fotografías.")
        require(authenticatedUserId == userId) {
            "No puedes eliminar fotografías de otra cuenta."
        }
        require(storagePath.startsWith("$userId/")) {
            "La fotografía no pertenece a esta cuenta."
        }
        require(!storagePath.contains("..")) { "La ruta de la fotografía no es válida." }

        supabase.storage.from(BUCKET_NAME).delete(storagePath)
    }

    override suspend fun createTemporaryPhotoUrl(storagePath: String): String {
        require(storagePath.isNotBlank()) { "La ruta de la fotografía es obligatoria." }
        require(!storagePath.startsWith("/") && !storagePath.contains("..")) {
            "La ruta de la fotografía no es válida."
        }

        return supabase.storage.from(BUCKET_NAME)
            .createSignedUrl(path = storagePath, expiresIn = SIGNED_URL_DURATION)
    }

    private companion object {
        const val BUCKET_NAME = "profile-photos"
        const val MAX_IMAGE_BYTES = 10 * 1024 * 1024
        val ALLOWED_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")
        val SIGNED_URL_DURATION = 15.minutes
    }
}
