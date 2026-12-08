package com.etzitomx.app

import android.os.Bundle
import android.content.Intent
import com.etzitomx.app.navigation.AppDestination
import com.etzitomx.app.ui.profile.MyProfileScreen
import com.etzitomx.app.ui.profile.PublicProfileScreen
import com.etzitomx.app.ui.chat.ChatScreen
import com.etzitomx.app.ui.chat.InboxScreen
import com.etzitomx.app.ui.discovery.DiscoveryScreen
import com.etzitomx.app.data.remote.SupabaseClientProvider
import com.etzitomx.app.data.repository.SupabaseAuthRepository
import io.github.jan.supabase.gotrue.SessionStatus
import kotlinx.coroutines.launch
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF101018)
private val Panel = Color(0xFF1B1B27)
private val Accent = Color(0xFFE84C91)
private val Violet = Color(0xFF8B5CF6)
private val Muted = Color(0xFFAAA8B8)

class MainActivity : ComponentActivity() {
    private var recoveryLinkOpened by mutableStateOf(false)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleAuthIntent(intent)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Accent,
                    secondary = Violet,
                    background = Ink,
                    surface = Panel,
                    onPrimary = Color.White,
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            ) {
                EtzitoMXApp(
                    recoveryLinkOpened = recoveryLinkOpened,
                    onRecoveryHandled = { recoveryLinkOpened = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAuthIntent(intent)
    }

    private fun handleAuthIntent(intent: Intent?) {
        if (intent?.data != null) {
            if (intent.data?.getQueryParameter("mode") == "recovery") recoveryLinkOpened = true
            SupabaseClientProvider.client.handleDeeplinks(intent)
        }
    }
}

@Composable
private fun EtzitoMXApp(recoveryLinkOpened: Boolean, onRecoveryHandled: () -> Unit) {
    val auth = remember { SupabaseAuthRepository() }
    val scope = rememberCoroutineScope()
    var screen by remember { mutableStateOf(AppDestination.Welcome) }
    var authReady by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var messageIsError by remember { mutableStateOf(false) }
    var isChangingPassword by remember { mutableStateOf(false) }
    var selectedPublicProfileId by remember { mutableStateOf<String?>(null) }
    var activeConversationId by remember { mutableStateOf<String?>(null) }
    var chatBackDestination by remember { mutableStateOf(AppDestination.PublicProfile) }

    LaunchedEffect(recoveryLinkOpened) {
        if (recoveryLinkOpened) {
            isChangingPassword = true
            screen = AppDestination.ResetPassword
        }
    }

    LaunchedEffect(Unit) {
        SupabaseClientProvider.client.gotrue.sessionStatus.collect { status ->
            when (status) {
                is SessionStatus.Authenticated -> {
                    if (!isChangingPassword) screen = AppDestination.Home
                    authReady = true
                }
                SessionStatus.NotAuthenticated -> {
                    if (screen == AppDestination.Home || screen == AppDestination.Profile || screen == AppDestination.PublicProfile || screen == AppDestination.Inbox || screen == AppDestination.Chat) screen = AppDestination.Welcome
                    authReady = true
                }
                SessionStatus.LoadingFromStorage -> authReady = false
                SessionStatus.NetworkError -> authReady = true
            }
        }
    }

    fun perform(action: suspend () -> Unit, success: String, after: () -> Unit = {}) {
        scope.launch {
            busy = true
            message = null
            try {
                action()
                messageIsError = false
                message = success
                after()
            } catch (error: Exception) {
                messageIsError = true
                message = error.message ?: "No se pudo completar la operación."
            } finally { busy = false }
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
        if (!authReady) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Accent)
            }
        } else when (screen) {
            AppDestination.Welcome -> WelcomeScreen(
                onCreateAccount = { message = null; screen = AppDestination.Register },
                onLogin = { message = null; screen = AppDestination.Login }
            )
            AppDestination.Login -> AuthScreen(
                title = "Qué gusto verte", subtitle = "Inicia sesión para continuar.",
                submitLabel = "Iniciar sesión", showName = false, recoveryMode = false,
                busy = busy, message = message, messageIsError = messageIsError,
                onClearMessage = { message = null },
                onSubmit = { email, password, _ ->
                    perform({ auth.signIn(email, password) }, "Sesión iniciada.") { screen = AppDestination.Home }
                },
                onBack = { screen = AppDestination.Welcome },
                onOther = { message = null; screen = AppDestination.Register },
                otherLabel = "Crear una cuenta",
                onRecovery = { message = null; screen = AppDestination.Recovery }
            )
            AppDestination.Register -> AuthScreen(
                title = "Crea tu cuenta", subtitle = "Tu próximo encuentro empieza aquí.",
                submitLabel = "Crear cuenta", showName = true, recoveryMode = false,
                busy = busy, message = message, messageIsError = messageIsError,
                onClearMessage = { message = null },
                onSubmit = { email, password, name ->
                    perform(
                        { auth.signUp(email, password, name) },
                        "Te enviamos un correo para confirmar tu cuenta. Confirma tu dirección y después inicia sesión."
                    ) { screen = AppDestination.Login }
                },
                onBack = { screen = AppDestination.Welcome },
                onOther = { message = null; screen = AppDestination.Login },
                otherLabel = "Ya tengo una cuenta",
                onRecovery = null
            )
            AppDestination.Recovery -> AuthScreen(
                title = "Recuperar acceso", subtitle = "Te enviaremos instrucciones a tu correo.",
                submitLabel = "Enviar instrucciones", showName = false, recoveryMode = true,
                busy = busy, message = message, messageIsError = messageIsError,
                onClearMessage = { message = null },
                onSubmit = { email, _, _ ->
                    perform(
                        { auth.sendPasswordRecovery(email) },
                        "Si el correo corresponde a una cuenta, recibirás instrucciones para recuperar el acceso."
                    )
                },
                onBack = { screen = AppDestination.Login },
                onOther = { screen = AppDestination.Login },
                otherLabel = "Volver al inicio de sesión",
                onRecovery = null
            )
            AppDestination.Home -> DiscoveryScreen(
                onOpenInbox = { screen = AppDestination.Inbox },
                onLogout = { perform({ auth.signOut() }, "Sesión cerrada.") { screen = AppDestination.Welcome } },
                onOpenProfile = { screen = AppDestination.Profile },
                onOpenPublicProfile = { profileId ->
                    selectedPublicProfileId = profileId
                    screen = AppDestination.PublicProfile
                },
                logoutBusy = busy
            )
            AppDestination.Profile -> MyProfileScreen(onBack = { screen = AppDestination.Home })
            AppDestination.PublicProfile -> selectedPublicProfileId?.let { profileId ->
                PublicProfileScreen(
                    profileId = profileId,
                    onBack = { screen = AppDestination.Home },
                    onConversationReady = { conversationId ->
                        activeConversationId = conversationId
                        chatBackDestination = AppDestination.PublicProfile
                        screen = AppDestination.Chat
                    }
                )
            } ?: run { screen = AppDestination.Home }
            AppDestination.Inbox -> InboxScreen(
                onBack = { screen = AppDestination.Home },
                onOpenChat = { conversationId, peerUserId ->
                    activeConversationId = conversationId
                    selectedPublicProfileId = peerUserId
                    chatBackDestination = AppDestination.Inbox
                    screen = AppDestination.Chat
                }
            )
            AppDestination.Chat -> activeConversationId?.let { conversationId ->
                ChatScreen(
                    conversationId = conversationId,
                    onBack = { screen = chatBackDestination }
                )
            } ?: run { screen = AppDestination.Home }
            AppDestination.ResetPassword -> ResetPasswordScreen(
                busy = busy,
                message = message,
                messageIsError = messageIsError,
                onSubmit = { newPassword ->
                    perform({ auth.updatePassword(newPassword) }, "Tu contraseña se actualizó correctamente.") {
                        isChangingPassword = false
                        onRecoveryHandled()
                        screen = AppDestination.Home
                    }
                },
                onMessageClear = { message = null }
            )
        }
    }
}

@Composable
private fun WelcomeScreen(onCreateAccount: () -> Unit, onLogin: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF251426), Ink, Color(0xFF111321))
                )
            )
            .padding(horizontal = 26.dp, vertical = 28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandMark()
                Text(
                    "etzitoMX",
                    modifier = Modifier.padding(start = 10.dp),
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 30.dp)
                        .background(
                            Brush.linearGradient(listOf(Accent, Violet)),
                            CircleShape
                        )
                        .padding(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF241B30), CircleShape)
                            .padding(horizontal = 34.dp, vertical = 30.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("♡", fontSize = 76.sp, color = Color.White)
                    }
                }
                Text(
                    "Conecta a tu manera.",
                    fontSize = 31.sp,
                    lineHeight = 37.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    "Conoce personas, crea conexiones y descubre nuevas historias.",
                    modifier = Modifier.padding(top = 14.dp, start = 12.dp, end = 12.dp),
                    color = Muted,
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    textAlign = TextAlign.Center
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                PrimaryAction("Crear cuenta", onCreateAccount)
                Spacer(Modifier.height(12.dp))
                TextButton(
                    onClick = onLogin,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ya tengo una cuenta", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    "Comunidad exclusiva para mayores de 18 años.",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp),
                    color = Muted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    "Tu privacidad y seguridad importan.",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    color = Muted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun BrandMark() {
    Box(
        modifier = Modifier
            .background(Brush.linearGradient(listOf(Accent, Violet)), RoundedCornerShape(13.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text("e", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun AuthScreen(
    title: String,
    subtitle: String,
    submitLabel: String,
    showName: Boolean,
    recoveryMode: Boolean,
    busy: Boolean,
    message: String?,
    messageIsError: Boolean,
    onClearMessage: () -> Unit,
    onSubmit: (String, String, String) -> Unit,
    onBack: () -> Unit,
    onOther: () -> Unit,
    otherLabel: String,
    onRecovery: (() -> Unit)?
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var acceptedAge by remember { mutableStateOf(false) }

    val validEmail = email.trim().contains("@") && email.trim().contains(".")
    val validPassword = password.length >= 8
    val canSubmit = when {
        showName -> name.isNotBlank() && validEmail && validPassword && confirmPassword == password && acceptedAge
        recoveryMode -> validEmail
        else -> validEmail && password.isNotBlank()
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.Start
    ) {
        TextButton(onClick = onBack) { Text("←  Volver", color = Muted) }
        Spacer(Modifier.height(28.dp))
        BrandMark()
        Text(title, modifier = Modifier.padding(top = 28.dp), fontSize = 29.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, modifier = Modifier.padding(top = 8.dp, bottom = 26.dp), color = Muted, fontSize = 15.sp)

        if (showName) {
            FormField(name, { name = it; onClearMessage() }, "Nombre para mostrar")
            Spacer(Modifier.height(14.dp))
        }
        FormField(email, { email = it; onClearMessage() }, "Correo electrónico", KeyboardType.Email)

        if (!recoveryMode) {
            Spacer(Modifier.height(14.dp))
            FormField(password, { password = it; onClearMessage() }, "Contraseña", KeyboardType.Password, password = true)
            if (showName) {
                Spacer(Modifier.height(14.dp))
                FormField(confirmPassword, { confirmPassword = it; onClearMessage() }, "Confirmar contraseña", KeyboardType.Password, password = true)
                Text("Usa al menos 8 caracteres.", modifier = Modifier.padding(top = 7.dp), color = Muted, fontSize = 12.sp)
            }
        }

        if (onRecovery != null) {
            TextButton(onClick = onRecovery, modifier = Modifier.align(Alignment.End)) {
                Text("¿Olvidaste tu contraseña?", color = Accent)
            }
        }
        if (showName) {
            Row(modifier = Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = acceptedAge, onCheckedChange = { acceptedAge = it; onClearMessage() })
                Text("Confirmo que tengo 18 años o más.", color = Muted, fontSize = 13.sp)
            }
        }
        message?.let {
            Text(it, modifier = Modifier.fillMaxWidth().padding(top = 12.dp), color = if (messageIsError) Color(0xFFFF8A8A) else Color(0xFF8DE0AE), fontSize = 13.sp)
        }
        Spacer(Modifier.height(22.dp))
        if (busy) {
            Box(Modifier.fillMaxWidth().height(54.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Accent)
            }
        } else {
            PrimaryAction(submitLabel, { onSubmit(email.trim(), password, name.trim()) }, enabled = canSubmit)
        }
        TextButton(onClick = onOther, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Text(otherLabel, color = Color.White)
        }
        Text(
            "Al continuar aceptas nuestras condiciones y política de privacidad.",
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center
        )
    }
}


@Composable
private fun ResetPasswordScreen(
    busy: Boolean,
    message: String?,
    messageIsError: Boolean,
    onSubmit: (String) -> Unit,
    onMessageClear: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    val valid = password.length >= 8 && password == confirmation
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.Center
    ) {
        BrandMark()
        Text("Nueva contraseña", modifier = Modifier.padding(top = 28.dp), fontSize = 29.sp, fontWeight = FontWeight.Bold)
        Text("Crea una contraseña nueva para recuperar el acceso a tu cuenta.", modifier = Modifier.padding(top = 8.dp, bottom = 24.dp), color = Muted)
        FormField(password, { password = it; onMessageClear() }, "Nueva contraseña", KeyboardType.Password, password = true)
        Spacer(Modifier.height(14.dp))
        FormField(confirmation, { confirmation = it; onMessageClear() }, "Confirmar contraseña", KeyboardType.Password, password = true)
        Text("Debe tener al menos 8 caracteres y coincidir en ambos campos.", modifier = Modifier.padding(top = 8.dp), color = Muted, fontSize = 12.sp)
        message?.let {
            Text(it, modifier = Modifier.fillMaxWidth().padding(top = 14.dp), color = if (messageIsError) Color(0xFFFF8A8A) else Color(0xFF8DE0AE), fontSize = 13.sp)
        }
        Spacer(Modifier.height(22.dp))
        if (busy) {
            Box(Modifier.fillMaxWidth().height(54.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Accent) }
        } else {
            PrimaryAction("Guardar nueva contraseña", { onSubmit(password) }, enabled = valid)
        }
    }
}

@Composable
private fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    password: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp)
    )
}

@Composable
private fun PrimaryAction(label: String, onClick: () -> Unit, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Accent)
    ) {
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PreviewHome(onLogout: () -> Unit, onOpenProfile: () -> Unit, busy: Boolean) {
    Column(
        modifier = Modifier.fillMaxSize().background(Ink).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BrandMark()
        Text("Tu comunidad comienza aquí", modifier = Modifier.padding(top = 22.dp), fontSize = 25.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(
            "Tu sesión está conectada con Supabase. Pronto podrás descubrir perfiles y conectar con otras personas.",
            modifier = Modifier.padding(top = 12.dp),
            color = Muted, textAlign = TextAlign.Center, lineHeight = 22.sp
        )
        Spacer(Modifier.height(24.dp))
        PrimaryAction("Mi perfil", onOpenProfile)
        TextButton(onClick = onLogout, enabled = !busy, modifier = Modifier.padding(top = 18.dp)) {
            Text("Cerrar sesión", color = Accent)
        }
    }
}
