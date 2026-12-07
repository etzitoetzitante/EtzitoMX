package com.etzitomx.app.data.repository

import com.etzitomx.app.data.model.PhotoDto

/**
 * Coordinates Storage and the photos table.
 * The signed-in user's ID is always read from the active Supabase session.
 */
class ProfilePhotoUploadCoordinator(
    private val userRepository: UserRepository = SupabaseUserRepository(),
    private val photoRepository: PhotoRepository = SupabasePhotoRepository(),
    private val storageRepository: ProfilePhotoStorageRepository =
        SupabaseProfilePhotoStorageRepository()
) {

    suspend fun uploadPhoto(
        imageBytes: ByteArray,
        fileExtension: String,
        caption: String = "",
        sortOrder: Int = 0
    ): PhotoDto {
        val user = userRepository.getCurrentUser()
            ?: throw IllegalStateException("Inicia sesión para agregar fotografías.")

        val uploaded = storageRepository.uploadProfilePhoto(
            userId = user.id,
            imageBytes = imageBytes,
            fileExtension = fileExtension
        )

        return try {
            photoRepository.registerPhoto(
                userId = user.id,
                storagePath = uploaded.storagePath,
                caption = caption,
                sortOrder = sortOrder
            )
        } catch (error: Exception) {
            // Avoid leaving an orphaned Storage object if the metadata insert fails.
            try {
                storageRepository.deletePhotoObject(user.id, uploaded.storagePath)
            } catch (cleanupError: Exception) {
                error.addSuppressed(cleanupError)
            }
            throw error
        }
    }

    suspend fun hideAndDeletePhoto(photoId: String) {
        val user = userRepository.getCurrentUser()
            ?: throw IllegalStateException("Inicia sesión para administrar tus fotografías.")

        val photo = photoRepository.getVisiblePhotos(user.id)
            .firstOrNull { it.id == photoId }
            ?: throw IllegalArgumentException("No se encontró esa fotografía visible.")

        // Hide the database record first; if Storage deletion fails, the image stays hidden.
        photoRepository.hidePhoto(user.id, photo.id)
        storageRepository.deletePhotoObject(user.id, photo.storagePath)
    }

    suspend fun getMyVisiblePhotos(): List<PhotoDto> {
        val user = userRepository.getCurrentUser()
            ?: throw IllegalStateException("Inicia sesión para ver tus fotografías.")
        return photoRepository.getVisiblePhotos(user.id)
    }

    suspend fun createTemporaryPhotoUrl(storagePath: String): String {
        val user = userRepository.getCurrentUser()
            ?: throw IllegalStateException("Inicia sesión para ver fotografías.")
        require(storagePath.startsWith("${user.id}/")) {
            "La fotografía no pertenece a esta cuenta."
        }
        return storageRepository.createTemporaryPhotoUrl(storagePath)
    }
}
