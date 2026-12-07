package com.etzitomx.app.data.repository

import com.etzitomx.app.data.model.PhotoDto

interface PhotoRepository {
    suspend fun getVisiblePhotos(userId: String): List<PhotoDto>
    suspend fun registerPhoto(
        userId: String,
        storagePath: String,
        caption: String = "",
        sortOrder: Int = 0
    ): PhotoDto
    suspend fun hidePhoto(userId: String, photoId: String)
}
