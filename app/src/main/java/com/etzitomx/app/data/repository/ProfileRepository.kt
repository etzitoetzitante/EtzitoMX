package com.etzitomx.app.data.repository

import com.etzitomx.app.data.model.ProfileDto

interface ProfileRepository {
    suspend fun getProfile(userId: String): ProfileDto?
    suspend fun getDiscoverableProfiles(currentUserId: String, limit: Int = 40): List<ProfileDto>
    suspend fun updateProfile(
        userId: String,
        username: String?,
        displayName: String,
        bio: String,
        isDiscoverable: Boolean
    )
}
