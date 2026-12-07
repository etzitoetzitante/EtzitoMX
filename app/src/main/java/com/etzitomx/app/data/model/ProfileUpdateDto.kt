package com.etzitomx.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProfileUpdateDto(
    val username: String? = null,
    @SerialName("display_name")
    val displayName: String,
    val bio: String,
    @SerialName("is_discoverable")
    val isDiscoverable: Boolean
)
