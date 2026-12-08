package com.etzitomx.app.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.etzitomx.app.data.remote.SupabaseClientProvider
import com.etzitomx.app.data.repository.ChatMessageDto
import com.etzitomx.app.data.repository.SupabaseChatRepository
import io.github.jan.supabase.realtime.PostgresAction
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

private val ChatBackground = Color(0xFF101018)
private val ChatPanel = Color(0xFF1B1B27)
private val ChatAccent = Color(0xFFE84C91)
private val ChatMuted = Color(0xFFAAA8B8)

@Composable
fun ChatScreen(
    conversationId: String,
    onBack: () -> Unit
) {
    val repository = remember { SupabaseChatRepository() }
    val supabase = remember { SupabaseClientProvider.client }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val currentUserId = remember { runCatching { repository.currentUserId() }.getOrNull() }
    var messages by remember { mutableStateOf<List<ChatMessageDto>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var sending by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    suspend fun refreshMessagesAndRead() {
        messages = repository.loadMessages(conversationId)
        repository.markConversationRead(conversationId)
    }

    LaunchedEffect(conversationId) {
        loading = true
        errorMessage = null
        try {
            refreshMessagesAndRead()
            val channel = supabase.channel("chat-messages-$conversationId")
            val changes = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
                table = "messages"
                filter = "conversation_id=eq.$conversationId"
            }
            val collector = launch {
                changes.collect {
                    try {
                        refreshMessagesAndRead()
                    } catch (error: Exception) {
                        errorMessage = error.message ?: "No se pudieron actualizar los mensajes."
                    }
                }
            }
            try {
                channel.subscribe(blockUntilSubscribed = true)
                refreshMessagesAndRead()
                loading = false
                awaitCancellation()
            } finally {
                collector.cancel()
                supabase.realtime.removeChannel(channel)
            }
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (error: Exception) {
            errorMessage = error.message ?: "No se pudo conectar el chat en tiempo real."
        } finally {
            loading = false
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    Column(modifier = Modifier.fillMaxSize().background(ChatBackground)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(ChatPanel).padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("← Volver", color = ChatAccent) }
            Column(modifier = Modifier.weight(1f)) {
                Text("Chat privado", color = Color.White, fontWeight = FontWeight.Bold)
                Text("Tus mensajes son privados", color = ChatMuted, style = MaterialTheme.typography.labelSmall)
            }
        }

        if (loading && messages.isEmpty()) {
            Box(Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ChatAccent)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { it.id }) { message ->
                    val mine = message.senderId == currentUserId
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (mine) Color(0xFF71365E) else ChatPanel,
                            shape = RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomStart = if (mine) 18.dp else 4.dp,
                                bottomEnd = if (mine) 4.dp else 18.dp
                            ),
                            modifier = Modifier.fillMaxWidth(0.86f)
                        ) {
                            Text(
                                message.body,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        errorMessage?.let {
            Text(it, color = Color(0xFFFF8A8A), modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth().background(ChatPanel).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(5000) },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Escribe un mensaje…", color = ChatMuted) },
                maxLines = 4,
                enabled = !sending
            )
            Button(
                onClick = {
                    scope.launch {
                        sending = true
                        errorMessage = null
                        try {
                            repository.sendMessage(conversationId, draft)
                            draft = ""
                            refreshMessagesAndRead()
                        } catch (error: Exception) {
                            errorMessage = error.message ?: "No se pudo enviar el mensaje."
                        } finally {
                            sending = false
                        }
                    }
                },
                enabled = draft.isNotBlank() && !sending
            ) {
                Text(if (sending) "…" else "Enviar")
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}
