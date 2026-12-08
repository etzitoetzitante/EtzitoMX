package com.etzitomx.app.data.repository

import com.etzitomx.app.data.remote.SupabaseClientProvider
import io.github.jan.supabase.SupabaseClient
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

class SupabaseSocialRepository(
    private val supabase: SupabaseClient = SupabaseClientProvider.client
) {
    suspend fun isFavorite(targetUserId: String): Boolean {
        val currentUserId = requireCurrentUserId()
        require(targetUserId != currentUserId) { "No puedes agregarte a favoritos." }
        return supabase.postgrest["favorites"].select {
            eq("user_id", currentUserId)
            eq("favorite_user_id", targetUserId)
            limit(count = 1)
        }.decodeList<FavoriteRow>().isNotEmpty()
    }

    suspend fun addFavorite(targetUserId: String) {
        val currentUserId = requireCurrentUserId()
        require(targetUserId != currentUserId) { "No puedes agregarte a favoritos." }
        if (isFavorite(targetUserId)) return
        supabase.postgrest["favorites"].insert(
            FavoriteInsertDto(userId = currentUserId, favoriteUserId = targetUserId)
        )
    }

    suspend fun removeFavorite(targetUserId: String) {
        val currentUserId = requireCurrentUserId()
        supabase.postgrest["favorites"].delete {
            eq("user_id", currentUserId)
            eq("favorite_user_id", targetUserId)
        }
    }

    suspend fun getOrCreateConversation(targetUserId: String): String {
        val currentUserId = requireCurrentUserId()
        require(targetUserId.isNotBlank() && targetUserId != currentUserId) {
            "No puedes iniciar una conversación contigo mismo."
        }

        val firstUserId = minOf(currentUserId, targetUserId)
        val secondUserId = maxOf(currentUserId, targetUserId)
        val existing = supabase.postgrest["conversations"].select {
            eq("user_one_id", firstUserId)
            eq("user_two_id", secondUserId)
            limit(count = 1)
        }.decodeList<ConversationIdDto>().firstOrNull()

        if (existing != null) return existing.id

        return try {
            supabase.postgrest["conversations"].insert(
                ConversationInsertDto(
                    userOneId = firstUserId,
                    userTwoId = secondUserId,
                    createdBy = currentUserId
                )
            ).decodeSingle<ConversationIdDto>().id
        } catch (error: Exception) {
            // If both participants create the chat at once, the unique pair index
            // lets one insert win; the other client reuses that conversation.
            val createdByOtherRequest = supabase.postgrest["conversations"].select {
                eq("user_one_id", firstUserId)
                eq("user_two_id", secondUserId)
                limit(count = 1)
            }.decodeList<ConversationIdDto>().firstOrNull()
            createdByOtherRequest?.id ?: throw error
        }
    }

    private fun requireCurrentUserId(): String =
        supabase.gotrue.currentSessionOrNull()?.user?.id
            ?: throw IllegalStateException("Inicia sesión para continuar.")

    @Serializable
    private data class FavoriteRow(
        val user_id: String,
        val favorite_user_id: String
    )

    @Serializable
    private data class FavoriteInsertDto(
        @SerialName("user_id") val userId: String,
        @SerialName("favorite_user_id") val favoriteUserId: String
    )

    @Serializable
    private data class ConversationInsertDto(
        @SerialName("user_one_id") val userOneId: String,
        @SerialName("user_two_id") val userTwoId: String,
        @SerialName("created_by") val createdBy: String
    )

    @Serializable
    private data class ConversationIdDto(val id: String)
}
