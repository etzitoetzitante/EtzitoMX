package com.etzitomx.app.ui.discovery

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.etzitomx.app.data.location.AndroidLocationProvider
import com.etzitomx.app.data.remote.SupabaseClientProvider
import com.etzitomx.app.data.repository.SupabaseDiscoveryRepository
import com.etzitomx.app.data.repository.SupabaseProfileRepository
import com.etzitomx.app.data.repository.SupabasePhotoRepository
import com.etzitomx.app.data.repository.SupabaseProfilePhotoStorageRepository
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

private val DiscoveryBackground = Color(0xFF101018)
private val DiscoveryPanel = Color(0xFF1B1B27)
private val DiscoveryAccent = Color(0xFFE84C91)
private val DiscoveryMuted = Color(0xFFAAA8B8)
private val DiscoveryViolet = Color(0xFF8B5CF6)

private data class DiscoveryItem(
    val id: String,
    val username: String?,
    val displayName: String,
    val bio: String,
    val distanceLabel: String? = null
)

@Composable
fun DiscoveryScreen(onOpenProfile: () -> Unit, onOpenPublicProfile: (String) -> Unit, onOpenInbox: () -> Unit, onLogout: () -> Unit, logoutBusy: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profileRepository = remember { SupabaseProfileRepository() }
    val discoveryRepository = remember { SupabaseDiscoveryRepository() }
    val userId = remember { SupabaseClientProvider.client.gotrue.currentSessionOrNull()?.user?.id }

    var profiles by remember { mutableStateOf<List<DiscoveryItem>>(emptyList()) }
    var searchText by remember { mutableStateOf("") }
    var nearbyMode by remember { mutableStateOf(false) }
    var radiusKm by remember { mutableIntStateOf(25) }
    var loading by remember { mutableStateOf(true) }
    var locationBusy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    suspend fun loadAllProfiles() {
        val activeUser = userId ?: throw IllegalStateException("Inicia sesión para descubrir perfiles.")
        profiles = profileRepository.getDiscoverableProfiles(activeUser, 40).map {
            DiscoveryItem(it.id, it.username, it.displayName, it.bio)
        }
        nearbyMode = false
    }

    suspend fun loadNearbyProfiles() {
        profiles = discoveryRepository.getNearbyProfiles(radiusKm).map {
            DiscoveryItem(it.id, it.username, it.displayName, it.bio, it.distanceLabel)
        }
        nearbyMode = true
    }

    suspend fun shareLocationAndLoad() {
        locationBusy = true
        loading = true
        errorMessage = null
        infoMessage = null
        try {
            val location = AndroidLocationProvider.getCurrentLocation(context)
                ?: throw IllegalStateException("No pudimos obtener tu ubicación. Activa la ubicación del dispositivo e inténtalo de nuevo.")
            discoveryRepository.updateMyLocation(location.latitude, location.longitude)
            loadNearbyProfiles()
            infoMessage = "Ubicación aproximada compartida para descubrir perfiles cercanos."
        } catch (error: Exception) {
            errorMessage = error.message ?: "No se pudo activar la búsqueda cercana."
        } finally {
            locationBusy = false
            loading = false
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            scope.launch { shareLocationAndLoad() }
        } else {
            errorMessage = "No concediste permiso de ubicación. Puedes seguir descubriendo perfiles sin compartirla."
        }
    }

    fun requestNearby() {
        val fine = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) scope.launch { shareLocationAndLoad() }
        else locationPermissionLauncher.launch(arrayOf(
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION
        ))
    }

    LaunchedEffect(userId) {
        loading = true
        try { loadAllProfiles() }
        catch (error: Exception) { errorMessage = error.message ?: "No se pudieron cargar los perfiles." }
        finally { loading = false }
    }

    val filteredProfiles = profiles.filter { profile ->
        val query = searchText.trim().lowercase()
        query.isBlank() || profile.displayName.lowercase().contains(query) ||
            profile.username.orEmpty().lowercase().contains(query) || profile.bio.lowercase().contains(query)
    }

    Column(Modifier.fillMaxSize().background(DiscoveryBackground).padding(horizontal = 18.dp, vertical = 14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text("etzitoMX", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Text("Descubre nuevas conexiones", color = DiscoveryMuted, style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onOpenInbox) { Text("Mensajes", color = DiscoveryAccent) }
            TextButton(onClick = onOpenProfile) { Text("Mi perfil", color = DiscoveryAccent) }
            TextButton(onClick = onLogout, enabled = !logoutBusy) { Text("Salir", color = DiscoveryMuted) }
        }

        Text("Descubrir", color = Color.White, style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp, bottom = 12.dp))

        OutlinedTextField(
            value = searchText, onValueChange = { searchText = it }, modifier = Modifier.fillMaxWidth(),
            singleLine = true, placeholder = { Text("Buscar nombre o usuario…") }, shape = RoundedCornerShape(15.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = DiscoveryAccent, unfocusedBorderColor = Color(0xFF444052),
                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                focusedPlaceholderColor = DiscoveryMuted, unfocusedPlaceholderColor = DiscoveryMuted
            )
        )

        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !nearbyMode, onClick = {
                if (nearbyMode) scope.launch {
                    loading = true
                    errorMessage = null
                    try {
                        discoveryRepository.clearMyLocation()
                        loadAllProfiles()
                        infoMessage = "Ubicación compartida desactivada y eliminada."
                    } catch (error: Exception) {
                        errorMessage = error.message ?: "No se pudo desactivar la ubicación."
                    } finally { loading = false }
                }
            }, label = { Text("Todos") })
            FilterChip(selected = nearbyMode, onClick = { requestNearby() }, label = { Text("Cerca de mí") })
        }

        if (nearbyMode) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(5, 10, 25).forEach { km ->
                    FilterChip(selected = radiusKm == km, onClick = {
                        radiusKm = km
                        scope.launch {
                            loading = true
                            errorMessage = null
                            try { loadNearbyProfiles() } catch (error: Exception) { errorMessage = error.message }
                            finally { loading = false }
                        }
                    }, label = { Text("${km} km") })
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = {
                    scope.launch {
                        loading = true
                        try {
                            discoveryRepository.clearMyLocation()
                            loadAllProfiles()
                            infoMessage = "Dejaste de compartir tu ubicación."
                        } catch (error: Exception) {
                            errorMessage = error.message ?: "No se pudo borrar la ubicación."
                        } finally { loading = false }
                    }
                }) { Text("Desactivar", color = DiscoveryAccent) }
            }
            Text(
                "La ubicación se redondea para proteger tu privacidad. Se utiliza solo para la búsqueda cercana y deja de aparecer en resultados después de 24 horas.",
                color = DiscoveryMuted, style = MaterialTheme.typography.bodySmall
            )
        }

        errorMessage?.let { Text(it, color = Color(0xFFFF8A8A), modifier = Modifier.padding(top = 8.dp)) }
        infoMessage?.let { Text(it, color = Color(0xFF8DE0AE), modifier = Modifier.padding(top = 8.dp)) }

        if (loading || locationBusy) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = DiscoveryAccent)
            }
        } else if (filteredProfiles.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (nearbyMode) "No encontramos perfiles cercanos" else "Todavía no hay perfiles para mostrar",
                        color = Color.White, fontWeight = FontWeight.Bold)
                    Text(if (nearbyMode) "Prueba ampliar el radio o vuelve más tarde." else "Cuando más personas se unan y activen su visibilidad, aparecerán aquí.",
                        color = DiscoveryMuted, modifier = Modifier.padding(top = 8.dp))
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filteredProfiles, key = { it.id }) { profile ->
                    Card(onClick = { onOpenPublicProfile(profile.id) }, colors = CardDefaults.cardColors(containerColor = DiscoveryPanel), shape = RoundedCornerShape(18.dp)) {
                        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            DiscoveryProfileAvatar(
                                profileId = profile.id,
                                displayName = profile.displayName
                            )
                            Column(Modifier.weight(1f).padding(start = 13.dp)) {
                                Text(profile.displayName.ifBlank { "Usuario EtzitoMX" }, color = Color.White, fontWeight = FontWeight.Bold)
                                Text(profile.username?.let { "@$it" } ?: "Sin nombre de usuario", color = DiscoveryMuted, style = MaterialTheme.typography.bodySmall)
                                if (profile.bio.isNotBlank()) Text(profile.bio, color = Color.White, style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2, modifier = Modifier.padding(top = 5.dp))
                                profile.distanceLabel?.let {
                                    Text(it, color = DiscoveryAccent, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscoveryProfileAvatar(
    profileId: String,
    displayName: String
) {
    val photoRepository = remember { SupabasePhotoRepository() }
    val storageRepository = remember { SupabaseProfilePhotoStorageRepository() }
    var photoUrl by remember(profileId) { mutableStateOf<String?>(null) }

    LaunchedEffect(profileId) {
        photoUrl = try {
            val firstVisiblePhoto = photoRepository.getVisiblePhotos(profileId).firstOrNull()
            firstVisiblePhoto?.let { storageRepository.createTemporaryPhotoUrl(it.storagePath) }
        } catch (_: Exception) {
            null
        }
    }

    Box(
        Modifier.size(64.dp).background(
            Brush.linearGradient(listOf(DiscoveryAccent, DiscoveryViolet)),
            CircleShape
        ),
        contentAlignment = Alignment.Center
    ) {
        if (photoUrl != null) {
            AsyncImage(
                model = photoUrl,
                contentDescription = "Foto de perfil",
                modifier = Modifier.fillMaxSize().clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(
                displayName.take(1).uppercase().ifBlank { "E" },
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
