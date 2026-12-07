package com.etzitomx.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PhotoInsertDto(
    @SerialName("user_id")
    val userId: String,
    @SerialName("storage_path")
    val storagePath: String,
    val caption: String = "",
    @SerialName("sort_order")
    val sortOrder: Int = 0,
    @SerialName("is_visible")
    val isVisible: Boolean = true
)
