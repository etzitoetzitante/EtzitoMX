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
        val normalizedEmail = email.trim()
        val normalizedDisplayName = displayName.trim()

        require(normalizedEmail.isNotBlank() && normalizedEmail.contains("@")) {
            "Escribe un correo electrónico válido."
        }
        require(password.length >= MIN_PASSWORD_LENGTH) {
            "La contraseña debe tener al menos $MIN_PASSWORD_LENGTH caracteres."
        }
        require(normalizedDisplayName.isNotBlank()) {
            "Escribe tu nombre para mostrar."
        }
        require(normalizedDisplayName.length <= MAX_DISPLAY_NAME_LENGTH) {
            "El nombre para mostrar no puede superar $MAX_DISPLAY_NAME_LENGTH caracteres."
        }

        supabase.gotrue.signUpWith(Email, redirectUrl = CALLBACK_URL) {
            this.email = normalizedEmail
            this.password = password
            data = buildJsonObject {
                put("display_name", normalizedDisplayName)
            }
        }
    }

    suspend fun signIn(email: String, password: String) {
        val normalizedEmail = email.trim()
        require(normalizedEmail.isNotBlank() && normalizedEmail.contains("@")) {
            "Escribe un correo electrónico válido."
        }
        require(password.isNotBlank()) { "Escribe tu contraseña." }

        supabase.gotrue.loginWith(Email) {
            this.email = normalizedEmail
            this.password = password
        }
    }

    suspend fun sendPasswordRecovery(email: String) {
        val normalizedEmail = email.trim()
        require(normalizedEmail.isNotBlank() && normalizedEmail.contains("@")) {
            "Escribe el correo asociado a tu cuenta."
        }

        supabase.gotrue.sendRecoveryEmail(
            email = normalizedEmail,
            redirectUrl = "$CALLBACK_URL?mode=recovery"
        )
    }

    suspend fun updatePassword(newPassword: String) {
        require(newPassword.length >= MIN_PASSWORD_LENGTH) {
            "La contraseña debe tener al menos $MIN_PASSWORD_LENGTH caracteres."
        }

        supabase.gotrue.modifyUser {
            password = newPassword
        }
    }

    suspend fun signOut() {
        supabase.gotrue.logout()
    }

    companion object {
        const val CALLBACK_URL = "com.etzitomx.app://login-callback"
        private const val MIN_PASSWORD_LENGTH = 8
        private const val MAX_DISPLAY_NAME_LENGTH = 60
    }
}
