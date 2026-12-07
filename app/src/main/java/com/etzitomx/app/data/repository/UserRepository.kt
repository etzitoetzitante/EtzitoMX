package com.etzitomx.app.data.repository

import com.etzitomx.app.data.model.AuthenticatedUser

interface UserRepository {
    suspend fun getCurrentUser(): AuthenticatedUser?
    suspend fun signOut()
}
