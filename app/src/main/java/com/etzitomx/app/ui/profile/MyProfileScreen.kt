package com.etzitomx.app.ui.profile

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.etzitomx.app.data.local.ProfilePhotoUriReader
import com.etzitomx.app.data.model.PhotoDto
import com.etzitomx.app.data.model.ProfileDto
import com.etzitomx.app.data.repository.ProfilePhotoUploadCoordinator
import com.etzitomx.app.data.repository.SupabaseProfileRepository
import com.etzitomx.app.data.repository.SupabaseUserRepository
import com.etzitomx.app.ui.components.ProfilePhotoPickerButton
import kotlinx.coroutines.launch

private val ProfileBackground = Color(0xFF101018)
private val ProfilePanel = Color(0xFF1B1B27)
private val ProfileAccent = Color(0xFFE84C91)
private val ProfileMuted = Color(0xFFAAA8B8)

@Composable
fun MyProfileScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val userRepository = remember { SupabaseUserRepository() }
    val profileRepository = remember { SupabaseProfileRepository() }
    val photoCoordinator = remember { ProfilePhotoUploadCoordinator() }

    var userId by remember { mutableStateOf<String?>(null) }
    var email by remember { mutableStateOf<String?>(null) }
    var profile by remember { mutableStateOf<ProfileDto?>(null) }
    var photos by remember { mutableStateOf<List<PhotoDto>>(emptyList()) }
    val photoUrls = remember { mutableStateMapOf<String, String>() }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var photoToDelete by remember { mutableStateOf<PhotoDto?>(null) }
    var displayName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var discoverable by remember { mutableStateOf(true) }

    suspend fun reloadProfile() {
        val user = userRepository.getCurrentUser()
        userId = user?.id
        email = user?.email
        if (user == null) {
            profile = null
            photos = emptyList()
            photoUrls.clear()
            return
        }
        profile = profileRepository.getProfile(user.id)
        val visiblePhotos = photoCoordinator.getMyVisiblePhotos()
        photos = visiblePhotos
        photoUrls.clear()
        visiblePhotos.forEach { photo ->
            photoUrls[photo.id] = photoCoordinator.createTemporaryPhotoUrl(photo.storagePath)
        }
    }

    LaunchedEffect(Unit) {
        loading = true
        try {
            reloadProfile()
        } catch (error: Exception) {
            errorMessage = error.message ?: "No se pudo cargar tu perfil."
        } finally {
            loading = false
        }
    }

    fun runProfileAction(action: suspend () -> Unit, success: String) {
        scope.launch {
            busy = true
            errorMessage = null
            infoMessage = null
            try {
                action()
                infoMessage = success
            } catch (error: Exception) {
                errorMessage = error.message ?: "Ocurrió un error. Inténtalo de nuevo."
            } finally {
                busy = false
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(ProfileBackground)
            .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        TextButton(onClick = onBack) { Text("←  Volver", color = ProfileMuted) }
        Text("Mi perfil", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
        Text("Tu espacio, tu identidad y tus fotografías.", color = ProfileMuted, modifier = Modifier.padding(top = 5.dp, bottom = 20.dp))

        if (loading) {
            Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ProfileAccent)
            }
        } else if (userId == null) {
            Card(colors = CardDefaults.cardColors(containerColor = ProfilePanel)) {
                Column(Modifier.padding(20.dp)) {
                    Text("Inicia sesión para ver tu perfil", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Esta pantalla está preparada para consultar Supabase. El inicio de sesión real todavía está pendiente de conectar.", color = ProfileMuted, modifier = Modifier.padding(top = 8.dp))
                }
            }
        } else if (profile == null) {
            Card(colors = CardDefaults.cardColors(containerColor = ProfilePanel)) {
                Column(Modifier.padding(20.dp)) {
                    Text("Aún no encontramos tu perfil", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("La cuenta está autenticada, pero no existe un registro en public.profiles. Revisaremos el alta automática del perfil al conectar Auth.", color = ProfileMuted, modifier = Modifier.padding(top = 8.dp))
                    OutlinedButton(onClick = { runProfileAction({ reloadProfile() }, "Perfil actualizado.") }, enabled = !busy, modifier = Modifier.padding(top = 12.dp)) {
                        Text("Volver a intentar")
                    }
                }
            }
        } else {
            val currentProfile = profile!!
            Card(colors = CardDefaults.cardColors(containerColor = ProfilePanel), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(68.dp).background(Brush.linearGradient(listOf(ProfileAccent, Color(0xFF8B5CF6))), CircleShape), contentAlignment = Alignment.Center) {
                            Text(currentProfile.displayName.take(1).uppercase().ifBlank { "E" }, color = Color.White, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                        }
                        Column(Modifier.padding(start = 14.dp).weight(1f)) {
                            Text(currentProfile.displayName, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                            Text(currentProfile.username?.let { "@$it" } ?: "Sin nombre de usuario", color = ProfileMuted)
                        }
                    }
                    Text(currentProfile.bio.ifBlank { "Aún no has agregado una descripción." }, color = ProfileMuted, modifier = Modifier.padding(top = 18.dp))
                    Text(email.orEmpty(), color = ProfileMuted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 12.dp))
                    Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (currentProfile.isDiscoverable) "Visible en descubrimiento" else "Perfil oculto en descubrimiento", color = Color.White)
                        TextButton(onClick = {
                            displayName = currentProfile.displayName
                            username = currentProfile.username.orEmpty()
                            bio = currentProfile.bio
                            discoverable = currentProfile.isDiscoverable
                            showEditor = true
                        }) { Text("Editar", color = ProfileAccent) }
                    }
                }
            }

            Row(Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Mis fotografías", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                    Text(photos.size.toString() + " fotografías visibles", color = ProfileMuted, style = MaterialTheme.typography.bodySmall)
                }
                ProfilePhotoPickerButton(enabled = !busy && photos.size < 6) { uri: Uri ->
                    scope.launch {
                        busy = true
                        errorMessage = null
                        infoMessage = null
                        try {
                            val imageFile = ProfilePhotoUriReader.read(context, uri)
                            photoCoordinator.uploadPhoto(imageBytes = imageFile.bytes, fileExtension = imageFile.extension, sortOrder = photos.size)
                            reloadProfile()
                            infoMessage = "Fotografía agregada a tu perfil."
                        } catch (error: Exception) {
                            errorMessage = error.message ?: "No se pudo subir la fotografía."
                        } finally {
                            busy = false
                        }
                    }
                }
            }

            if (photos.isEmpty()) {
                Card(colors = CardDefaults.cardColors(containerColor = ProfilePanel)) {
                    Text("Todavía no tienes fotografías. Agrega una para comenzar tu galería.", color = ProfileMuted, modifier = Modifier.padding(18.dp))
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxWidth().height(((photos.size + 1) / 2 * 190).dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    userScrollEnabled = false
                ) {
                    items(photos, key = { it.id }) { photo ->
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = ProfilePanel)) {
                            Column {
                                AsyncImage(model = photoUrls[photo.id], contentDescription = photo.caption.ifBlank { "Fotografía del perfil" }, modifier = Modifier.fillMaxWidth().aspectRatio(1f))
                                TextButton(onClick = { photoToDelete = photo }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                                    Text("Ocultar y eliminar", color = ProfileAccent)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (busy) {
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(18.dp), color = ProfileAccent, strokeWidth = 2.dp)
                Text("  Procesando…", color = ProfileMuted)
            }
        }
        errorMessage?.let { Text(it, color = Color(0xFFFF8A8A), modifier = Modifier.padding(top = 14.dp)) }
        infoMessage?.let { Text(it, color = Color(0xFF8DE0AE), modifier = Modifier.padding(top = 14.dp)) }
        Spacer(Modifier.height(28.dp))
    }

    if (showEditor && profile != null) {
        AlertDialog(
            onDismissRequest = { if (!busy) showEditor = false },
            title = { Text("Editar perfil") },
            text = {
                Column {
                    OutlinedTextField(value = displayName, onValueChange = { displayName = it.take(60) }, label = { Text("Nombre para mostrar") }, singleLine = true)
                    OutlinedTextField(value = username, onValueChange = { username = it.filter { char -> char.isLetterOrDigit() || char == '_' }.take(24) }, label = { Text("Nombre de usuario") }, singleLine = true, modifier = Modifier.padding(top = 8.dp))
                    OutlinedTextField(value = bio, onValueChange = { bio = it.take(500) }, label = { Text("Descripción") }, minLines = 3, modifier = Modifier.padding(top = 8.dp))
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Aparecer en descubrimiento")
                        Switch(checked = discoverable, onCheckedChange = { discoverable = it })
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = !busy && displayName.isNotBlank(), onClick = {
                    val activeUserId = userId ?: return@TextButton
                    runProfileAction({
                        profileRepository.updateProfile(activeUserId, username.trim().ifBlank { null }, displayName.trim(), bio.trim(), discoverable)
                        reloadProfile()
                        showEditor = false
                    }, "Tu perfil se guardó correctamente.")
                }) { Text("Guardar", color = ProfileAccent) }
            },
            dismissButton = { TextButton(onClick = { showEditor = false }, enabled = !busy) { Text("Cancelar") } }
        )
    }

    photoToDelete?.let { selectedPhoto ->
        AlertDialog(
            onDismissRequest = { if (!busy) photoToDelete = null },
            title = { Text("Eliminar fotografía") },
            text = { Text("La fotografía se ocultará del perfil y se intentará borrar del almacenamiento privado. Esta acción no se puede deshacer desde la app.") },
            confirmButton = {
                TextButton(enabled = !busy, onClick = {
                    runProfileAction({
                        try {
                            photoCoordinator.hideAndDeletePhoto(selectedPhoto.id)
                            photoToDelete = null
                        } catch (error: Exception) {
                            // The database row is hidden before Storage deletion; refresh the UI
                            // even if object cleanup fails, so the now-hidden photo disappears.
                            try { reloadProfile() } catch (_: Exception) { }
                            throw error
                        }
                        reloadProfile()
                    }, "Fotografía eliminada.")
                }) { Text("Eliminar", color = ProfileAccent) }
            },
            dismissButton = { TextButton(onClick = { photoToDelete = null }, enabled = !busy) { Text("Cancelar") } }
        )
    }
}
