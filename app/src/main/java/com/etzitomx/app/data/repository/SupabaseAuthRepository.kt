package com.etzitomx.app.data.repository

import com.etzitomx.app.data.remote.SupabaseClientProvider
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.gotrue.providers.builtin.Email
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SupabaseAuthRepository(
    private val supabase: SupabaseClient = SupabaseClientProvider.client
) {
    suspend fun signUp(email: String, password: String, displayName: String) {
        require(email.isNotBlank()) { "Escribe tu correo electrónico." }
        require(password.length >= 8) { "La contraseña debe tener al menos 8 caracteres." }
        require(displayName.isNotBlank()) { "Escribe tu nombre para mostrar." }

        supabase.gotrue.signUpWith(Email, redirectUrl = CALLBACK_URL) {
            this.email = email.trim()
            this.password = password
            data = buildJsonObject { put("display_name", displayName.trim()) }
        }
    }

    suspend fun signIn(email: String, password: String) {
        require(email.isNotBlank()) { "Escribe tu correo electrónico." }
        require(password.isNotBlank()) { "Escribe tu contraseña." }
        supabase.gotrue.loginWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }

    suspend fun sendPasswordRecovery(email: String) {
        require(email.isNotBlank()) { "Escribe el correo asociado a tu cuenta." }
        supabase.gotrue.sendRecoveryEmail(
            email = email.trim(),
            redirectUrl = "$CALLBACK_URL?mode=recovery"
        )
    }

    suspend fun updatePassword(newPassword: String) {
        require(newPassword.length >= 8) { "La contraseña debe tener al menos 8 caracteres." }
        supabase.gotrue.modifyUser {
            password = newPassword
        }
    }

    suspend fun signOut() {
        supabase.gotrue.logout()
    }

    companion object {
        const val CALLBACK_URL = "com.etzitomx.app://login-callback"
    }
}
