package com.etzitomx.app.data.repository

import com.etzitomx.app.data.model.ProfileDto
import com.etzitomx.app.data.remote.SupabaseClientProvider
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

data class InboxConversationPreview(
    val conversationId: String,
    val peerUserId: String,
    val displayName: String,
    val username: String?,
    val lastMessage: String,
    val updatedAt: String,
    val photoUrl: String?,
    val unreadCount: Long
)

class SupabaseInboxRepository(
    private val supabase: SupabaseClient = SupabaseClientProvider.client,
    private val profiles: SupabaseProfileRepository = SupabaseProfileRepository(),
    private val photos: SupabasePhotoRepository = SupabasePhotoRepository(),
    private val photoStorage: SupabaseProfilePhotoStorageRepository = SupabaseProfilePhotoStorageRepository()
) {
    suspend fun loadInbox(): List<InboxConversationPreview> {
        val currentUserId = supabase.gotrue.currentSessionOrNull()?.user?.id
            ?: throw IllegalStateException("Inicia sesión para consultar tus mensajes.")

        val unreadCounts = supabase.postgrest.rpc("get_my_unread_counts")
            .decodeList<UnreadCountDto>()
            .associate { it.conversationId to it.unreadCount }

        val asFirst = supabase.postgrest["conversations"].select {
            eq("user_one_id", currentUserId)
            order("created_at", Order.DESCENDING)
            limit(count = 40)
        }.decodeList<InboxConversationDto>()

        val asSecond = supabase.postgrest["conversations"].select {
            eq("user_two_id", currentUserId)
            order("created_at", Order.DESCENDING)
            limit(count = 40)
        }.decodeList<InboxConversationDto>()

        return (asFirst + asSecond)
            .distinctBy { it.id }
            .map { conversation ->
                val peerId = if (conversation.userOneId == currentUserId) conversation.userTwoId else conversation.userOneId
                val profile: ProfileDto? = try { profiles.getProfile(peerId) } catch (_: Exception) { null }
                val latestMessage = try {
                    supabase.postgrest["messages"].select {
                        eq("conversation_id", conversation.id)
                        order("created_at", Order.DESCENDING)
                        limit(count = 1)
                    }.decodeList<InboxMessageDto>().firstOrNull()
                } catch (_: Exception) { null }
                val photoUrl = try {
                    photos.getVisiblePhotos(peerId).sortedBy { it.sortOrder }.firstOrNull()
                        ?.let { photoStorage.createTemporaryPhotoUrl(it.storagePath) }
                } catch (_: Exception) { null }

                InboxConversationPreview(
                    conversationId = conversation.id,
                    peerUserId = peerId,
                    displayName = profile?.displayName?.ifBlank { null } ?: "Usuario EtzitoMX",
                    username = profile?.username,
                    lastMessage = latestMessage?.body ?: "Todavía no hay mensajes",
                    updatedAt = latestMessage?.createdAt ?: conversation.createdAt,
                    photoUrl = photoUrl,
                    unreadCount = unreadCounts[conversation.id] ?: 0L
                )
            }
            .sortedByDescending { it.updatedAt }
    }
}

@Serializable
private data class InboxConversationDto(
    val id: String,
    @SerialName("user_one_id") val userOneId: String,
    @SerialName("user_two_id") val userTwoId: String,
    @SerialName("created_at") val createdAt: String
)

@Serializable
private data class InboxMessageDto(
    val body: String,
    @SerialName("created_at") val createdAt: String
)

@Serializable
private data class UnreadCountDto(
    @SerialName("conversation_id") val conversationId: String,
    @SerialName("unread_count") val unreadCount: Long
)
