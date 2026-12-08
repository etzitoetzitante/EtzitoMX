package com.etzitomx.app.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.etzitomx.app.data.remote.SupabaseClientProvider
import com.etzitomx.app.data.repository.InboxConversationPreview
import com.etzitomx.app.data.repository.SupabaseInboxRepository
import io.github.jan.supabase.realtime.PostgresAction
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

private val InboxBackground = Color(0xFF101018)
private val InboxPanel = Color(0xFF1B1B27)
private val InboxAccent = Color(0xFFE84C91)
private val InboxMuted = Color(0xFFAAA8B8)
private val InboxViolet = Color(0xFF8B5CF6)

@Composable
fun InboxScreen(
    onBack: () -> Unit,
    onOpenChat: (conversationId: String, peerUserId: String) -> Unit
) {
    val repository = remember { SupabaseInboxRepository() }
    val supabase = remember { SupabaseClientProvider.client }
    val scope = rememberCoroutineScope()
    var conversations by remember { mutableStateOf<List<InboxConversationPreview>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    suspend fun refreshInbox() {
        try {
            conversations = repository.loadInbox()
            errorMessage = null
        } catch (error: Exception) {
            errorMessage = error.message ?: "No se pudieron cargar tus conversaciones."
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        refreshInbox()
        val channel = supabase.channel("inbox-messages")
        val changes = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
            table = "messages"
        }
        val collector = launch { changes.collect { refreshInbox() } }
        try {
            channel.subscribe(blockUntilSubscribed = true)
            refreshInbox()
            awaitCancellation()
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (error: Exception) {
            errorMessage = error.message ?: "No se pudo activar la actualización en tiempo real."
        } finally {
            collector.cancel()
            supabase.realtime.removeChannel(channel)
        }
    }

    val totalUnread = conversations.sumOf { it.unreadCount }

    Column(
        modifier = Modifier.fillMaxSize().background(InboxBackground).padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Mensajes", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    if (totalUnread == 0L) "Tus conversaciones privadas" else "$totalUnread mensajes sin leer",
                    color = if (totalUnread == 0L) InboxMuted else InboxAccent,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (totalUnread == 0L) FontWeight.Normal else FontWeight.SemiBold
                )
            }
            TextButton(onClick = onBack) { Text("Volver", color = InboxAccent) }
        }

        errorMessage?.let {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                Text(it, color = Color(0xFFFF8A8A))
                TextButton(onClick = {
                    loading = true
                    scope.launch { refreshInbox() }
                }) { Text("Reintentar", color = InboxAccent) }
            }
        }

        if (loading && conversations.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = InboxAccent)
            }
        } else if (conversations.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("♡", color = InboxAccent, style = MaterialTheme.typography.displayMedium)
                    Text("Aún no tienes conversaciones", color = Color.White, fontWeight = FontWeight.Bold)
                    Text(
                        "Cuando envíes un mensaje desde un perfil, tu chat aparecerá aquí.",
                        color = InboxMuted,
                        modifier = Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(top = 14.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(conversations, key = { it.conversationId }) { conversation ->
                    Card(
                        onClick = { onOpenChat(conversation.conversationId, conversation.peerUserId) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(17.dp),
                        colors = CardDefaults.cardColors(containerColor = InboxPanel)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(56.dp).background(
                                    androidx.compose.ui.graphics.Brush.linearGradient(listOf(InboxAccent, InboxViolet)),
                                    CircleShape
                                ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (conversation.photoUrl != null) {
                                    AsyncImage(
                                        model = conversation.photoUrl,
                                        contentDescription = "Foto de contacto",
                                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Text(
                                        conversation.displayName.take(1).uppercase().ifBlank { "E" },
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f).padding(start = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        conversation.displayName,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        formatInboxDate(conversation.updatedAt),
                                        color = InboxMuted,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        conversation.lastMessage,
                                        color = if (conversation.unreadCount > 0) Color.White else InboxMuted,
                                        fontWeight = if (conversation.unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (conversation.unreadCount > 0) {
                                        Box(
                                            modifier = Modifier.background(InboxAccent, RoundedCornerShape(50))
                                                .padding(horizontal = 8.dp, vertical = 3.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                if (conversation.unreadCount > 99) "99+" else conversation.unreadCount.toString(),
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                conversation.username?.let {
                                    Text("@$it", color = InboxAccent, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatInboxDate(value: String): String {
    return try {
        val instant = java.time.Instant.parse(value)
        java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale("es", "MX"))
            .withZone(java.time.ZoneId.systemDefault())
            .format(instant)
    } catch (_: Exception) {
        value.take(10)
    }
}
