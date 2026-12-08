package com.etzitomx.app.data.repository

import com.etzitomx.app.data.remote.SupabaseClientProvider
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SupabaseChatRepository(
    private val supabase: SupabaseClient = SupabaseClientProvider.client
) {
    fun currentUserId(): String =
        supabase.gotrue.currentSessionOrNull()?.user?.id
            ?: throw IllegalStateException("Inicia sesión para abrir tus mensajes.")

    suspend fun loadMessages(conversationId: String): List<ChatMessageDto> {
        requireConversationId(conversationId)
        return supabase.postgrest["messages"].select {
            eq("conversation_id", conversationId)
            order("created_at", Order.DESCENDING)
            limit(count = 100)
        }.decodeList<ChatMessageDto>().reversed()
    }

    suspend fun markConversationRead(conversationId: String) {
        supabase.postgrest.rpc(
            function = "mark_conversation_read",
            parameters = buildJsonObject { put("p_conversation_id", requireConversationId(conversationId)) }
        )
    }

    suspend fun sendMessage(conversationId: String, text: String) {
        val body = text.trim()
        require(body.isNotEmpty()) { "Escribe un mensaje antes de enviarlo." }
        require(body.length <= 5000) { "El mensaje no puede superar los 5000 caracteres." }

        supabase.postgrest["messages"].insert(
            ChatMessageInsertDto(
                conversationId = requireConversationId(conversationId),
                senderId = currentUserId(),
                body = body
            )
        )
    }

    private fun requireConversationId(value: String): String {
        require(value.isNotBlank()) { "La conversación no es válida." }
        return value
    }
}

@Serializable
data class ChatMessageDto(
    val id: String,
    @SerialName("conversation_id") val conversationId: String,
    @SerialName("sender_id") val senderId: String,
    val body: String,
    @SerialName("created_at") val createdAt: String
)

@Serializable
private data class ChatMessageInsertDto(
    @SerialName("conversation_id") val conversationId: String,
    @SerialName("sender_id") val senderId: String,
    val body: String
)
