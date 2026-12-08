package com.etzitomx.app.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.etzitomx.app.data.model.PhotoDto
import com.etzitomx.app.data.model.ProfileDto
import com.etzitomx.app.data.repository.SupabasePhotoRepository
import com.etzitomx.app.data.repository.SupabaseProfilePhotoStorageRepository
import com.etzitomx.app.data.repository.SupabaseProfileRepository
import com.etzitomx.app.data.repository.SupabaseSocialRepository
import kotlinx.coroutines.launch

private val PublicProfileBackground = Color(0xFF101018)
private val PublicProfilePanel = Color(0xFF1B1B27)
private val PublicProfileAccent = Color(0xFFE84C91)
private val PublicProfileMuted = Color(0xFFAAA8B8)
private val PublicProfileViolet = Color(0xFF8B5CF6)

private data class PublicPhoto(val photo: PhotoDto, val url: String)

@Composable
fun PublicProfileScreen(
    profileId: String,
    onBack: () -> Unit,
    onConversationReady: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val profileRepository = remember { SupabaseProfileRepository() }
    val photoRepository = remember { SupabasePhotoRepository() }
    val storageRepository = remember { SupabaseProfilePhotoStorageRepository() }
    val socialRepository = remember { SupabaseSocialRepository() }

    var profile by remember { mutableStateOf<ProfileDto?>(null) }
    var photos by remember { mutableStateOf<List<PublicPhoto>>(emptyList()) }
    var isFavorite by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var actionBusy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(profileId) {
        loading = true
        errorMessage = null
        try {
            profile = profileRepository.getProfile(profileId)
                ?: throw IllegalStateException("Este perfil ya no está disponible.")
            val visiblePhotos = photoRepository.getVisiblePhotos(profileId)
            photos = visiblePhotos.mapNotNull { photo ->
                try {
                    PublicPhoto(photo, storageRepository.createTemporaryPhotoUrl(photo.storagePath))
                } catch (_: Exception) {
                    null
                }
            }
            isFavorite = socialRepository.isFavorite(profileId)
        } catch (error: Exception) {
            errorMessage = error.message ?: "No se pudo cargar este perfil."
        } finally {
            loading = false
        }
    }

    Column(
        Modifier.fillMaxSize().background(PublicProfileBackground)
            .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        TextButton(onClick = onBack) { Text("← Volver a descubrir", color = PublicProfileAccent) }

        if (loading) {
            Box(Modifier.fillMaxWidth().height(320.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PublicProfileAccent)
            }
        } else if (errorMessage != null) {
            Text(errorMessage.orEmpty(), color = Color(0xFFFF8A8A), modifier = Modifier.padding(top = 24.dp))
        } else {
            profile?.let { user ->
                Box(
                    Modifier.fillMaxWidth().padding(top = 8.dp).background(
                        Brush.linearGradient(listOf(PublicProfileAccent, PublicProfileViolet)),
                        RoundedCornerShape(24.dp)
                    ).padding(2.dp)
                ) {
                    Column(
                        Modifier.fillMaxWidth().background(PublicProfilePanel, RoundedCornerShape(22.dp))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            Modifier.size(94.dp).background(
                                Brush.linearGradient(listOf(PublicProfileAccent, PublicProfileViolet)),
                                CircleShape
                            ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                user.displayName.take(1).uppercase().ifBlank { "E" },
                                color = Color.White,
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            user.displayName.ifBlank { "Usuario EtzitoMX" },
                            color = Color.White,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 14.dp)
                        )
                        Text(
                            user.username?.let { "@$it" } ?: "EtzitoMX",
                            color = PublicProfileAccent,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (user.bio.isNotBlank()) {
                            Text(
                                user.bio,
                                color = PublicProfileMuted,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(top = 14.dp)
                            )
                        }
                    }
                }

                Row(
                    Modifier.fillMaxWidth().padding(top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                actionBusy = true
                                errorMessage = null
                                try {
                                    if (isFavorite) socialRepository.removeFavorite(profileId)
                                    else socialRepository.addFavorite(profileId)
                                    isFavorite = !isFavorite
                                    infoMessage = if (isFavorite) "Agregado a tus favoritos." else "Eliminado de tus favoritos."
                                } catch (error: Exception) {
                                    errorMessage = error.message ?: "No se pudo actualizar favoritos."
                                } finally { actionBusy = false }
                            }
                        },
                        enabled = !actionBusy,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(if (isFavorite) "♥ Favorito" else "♡ Favorito")
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                actionBusy = true
                                errorMessage = null
                                try {
                                    val conversationId = socialRepository.getOrCreateConversation(profileId)
                                    onConversationReady(conversationId)
                                    infoMessage = "Conversación creada. El chat en tiempo real será la siguiente etapa."
                                } catch (error: Exception) {
                                    errorMessage = error.message ?: "No se pudo iniciar la conversación."
                                } finally { actionBusy = false }
                            }
                        },
                        enabled = !actionBusy,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = PublicProfileAccent),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Mensaje", color = Color.White)
                    }
                }

                infoMessage?.let {
                    Text(it, color = Color(0xFF8DE0AE), modifier = Modifier.padding(top = 10.dp))
                }
                errorMessage?.let {
                    Text(it, color = Color(0xFFFF8A8A), modifier = Modifier.padding(top = 10.dp))
                }

                Text(
                    "Fotos",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 24.dp, bottom = 12.dp)
                )
                if (photos.isEmpty()) {
                    Text("Esta persona aún no tiene fotos visibles.", color = PublicProfileMuted)
                } else {
                    photos.forEach { item ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                            colors = CardDefaults.cardColors(containerColor = PublicProfilePanel),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Column {
                                AsyncImage(
                                    model = item.url,
                                    contentDescription = item.photo.caption.ifBlank { "Foto de perfil" },
                                    modifier = Modifier.fillMaxWidth().height(260.dp),
                                    contentScale = ContentScale.Crop
                                )
                                if (item.photo.caption.isNotBlank()) {
                                    Text(
                                        item.photo.caption,
                                        color = Color.White,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
