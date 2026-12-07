package com.etzitomx.app.data.repository

import com.etzitomx.app.data.model.UploadedProfilePhoto

interface ProfilePhotoStorageRepository {
    suspend fun uploadProfilePhoto(
        userId: String,
        imageBytes: ByteArray,
        fileExtension: String
    ): UploadedProfilePhoto

    suspend fun createTemporaryPhotoUrl(storagePath: String): String
    suspend fun deletePhotoObject(userId: String, storagePath: String)
}
