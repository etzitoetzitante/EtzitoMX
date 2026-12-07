package com.etzitomx.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Data transfer object matching public.profiles in the EtzitoMX database.
 */
@Serializable
data class ProfileDto(
    val id: String,
    val username: String? = null,
    @SerialName("display_name")
    val displayName: String,
    val bio: String,
    @SerialName("is_discoverable")
    val isDiscoverable: Boolean,
    @SerialName("created_at")
    val createdAt: String,
    @SerialName("updated_at")
    val updatedAt: String
)
