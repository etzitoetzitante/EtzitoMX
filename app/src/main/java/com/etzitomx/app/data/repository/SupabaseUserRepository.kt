package com.etzitomx.app.data.repository

import com.etzitomx.app.data.model.AuthenticatedUser
import com.etzitomx.app.data.remote.SupabaseClientProvider
import io.github.jan.supabase.SupabaseClient

class SupabaseUserRepository(
    private val supabase: SupabaseClient = SupabaseClientProvider.client
) : UserRepository {

    override suspend fun getCurrentUser(): AuthenticatedUser? {
        val user = supabase.gotrue.currentSessionOrNull()?.user ?: return null
        return AuthenticatedUser(
            id = user.id,
            email = user.email
        )
    }

    override suspend fun signOut() {
        supabase.gotrue.logout()
    }
}
