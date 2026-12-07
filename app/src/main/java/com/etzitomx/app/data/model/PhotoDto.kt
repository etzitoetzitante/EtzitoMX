package com.etzitomx.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Data transfer object matching public.photos in the EtzitoMX database.
 * The actual image is stored in Supabase Storage; this row stores its path.
 */
@Serializable
data class PhotoDto(
    val id: String,
    @SerialName("user_id")
    val userId: String,
    @SerialName("storage_path")
    val storagePath: String,
    val caption: String,
    @SerialName("sort_order")
    val sortOrder: Int,
    @SerialName("is_visible")
    val isVisible: Boolean,
    @SerialName("created_at")
    val createdAt: String
)
