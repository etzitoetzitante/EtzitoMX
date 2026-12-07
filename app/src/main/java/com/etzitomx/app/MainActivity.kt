package com.etzitomx.app

import android.os.Bundle
import com.etzitomx.app.navigation.AppDestination
import com.etzitomx.app.ui.profile.MyProfileScreen
import com.etzitomx.app.data.remote.SupabaseClientProvider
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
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
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.data != null) {
            SupabaseClientProvider.client.handleDeeplinks(intent)
        }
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
                EtzitoMXApp()
            }
        }
    }
}

@Composable
private fun EtzitoMXApp() {
    var screen by remember { mutableStateOf(AppDestination.Welcome) }

    Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
        when (screen) {
            AppDestination.Welcome -> WelcomeScreen(
                onCreateAccount = { screen = AppDestination.Register },
                onLogin = { screen = AppDestination.Login }
            )
            AppDestination.Login -> AuthScreen(
                title = "Qué gusto verte",
                subtitle = "Inicia sesión para continuar.",
                submitLabel = "Iniciar sesión",
                showName = false,
                onSubmit = { screen = AppDestination.Home },
                onBack = { screen = AppDestination.Welcome },
                onOther = { screen = AppDestination.Register },
                otherLabel = "Crear una cuenta",
                onRecovery = { screen = AppDestination.Recovery }
            )
            AppDestination.Register -> AuthScreen(
                title = "Crea tu cuenta",
                subtitle = "Tu próximo encuentro empieza aquí.",
                submitLabel = "Crear cuenta",
                showName = true,
                onSubmit = { screen = AppDestination.Home },
                onBack = { screen = AppDestination.Welcome },
                onOther = { screen = AppDestination.Login },
                otherLabel = "Ya tengo una cuenta",
                onRecovery = null
            )
            AppDestination.Recovery -> AuthScreen(
                title = "Recuperar acceso",
                subtitle = "Te ayudaremos a recuperar tu cuenta.",
                submitLabel = "Enviar instrucciones",
                showName = false,
                passwordOnly = false,
                onSubmit = { screen = AppDestination.Login },
                onBack = { screen = AppDestination.Login },
                onOther = { screen = AppDestination.Login },
                otherLabel = "Volver al inicio de sesión",
                onRecovery = null
            )
            AppDestination.Home -> PreviewHome(onLogout = { screen = AppDestination.Welcome }, onOpenProfile = { screen = AppDestination.Profile })
            AppDestination.Profile -> MyProfileScreen(onBack = { screen = AppDestination.Home })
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
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    onOther: () -> Unit,
    otherLabel: String,
    onRecovery: (() -> Unit)?,
    passwordOnly: Boolean = true
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var acceptedAge by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.Start
    ) {
        TextButton(onClick = onBack) { Text("←  Volver", color = Muted) }
        Spacer(Modifier.height(28.dp))
        BrandMark()
        Text(
            title,
            modifier = Modifier.padding(top = 28.dp),
            fontSize = 29.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            subtitle,
            modifier = Modifier.padding(top = 8.dp, bottom = 26.dp),
            color = Muted,
            fontSize = 15.sp
        )

        if (showName) {
            FormField(
                value = name,
                onValueChange = { name = it },
                label = "Nombre para mostrar"
            )
            Spacer(Modifier.height(14.dp))
        }

        FormField(
            value = email,
            onValueChange = { email = it },
            label = "Correo electrónico",
            keyboardType = KeyboardType.Email
        )

        if (passwordOnly) {
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Contraseña") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = RoundedCornerShape(14.dp)
            )
        }

        if (onRecovery != null) {
            TextButton(
                onClick = onRecovery,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("¿Olvidaste tu contraseña?", color = Accent)
            }
        }

        if (showName) {
            Row(
                modifier = Modifier.padding(top = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = acceptedAge, onCheckedChange = { acceptedAge = it })
                Text(
                    "Confirmo que tengo 18 años o más.",
                    color = Muted,
                    fontSize = 13.sp
                )
            }
        }

        val canSubmit = when {
            showName -> name.isNotBlank() && email.isNotBlank() && password.isNotBlank() && acceptedAge
            passwordOnly -> email.isNotBlank() && password.isNotBlank()
            else -> email.isNotBlank()
        }

        Spacer(Modifier.height(22.dp))
        PrimaryAction(submitLabel, onSubmit, enabled = canSubmit)
        TextButton(
            onClick = onOther,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        ) {
            Text(otherLabel, color = Color.White)
        }
        Text(
            "Al continuar aceptas nuestras condiciones y política de privacidad.",
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            color = Muted,
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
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
private fun PreviewHome(onLogout: () -> Unit, onOpenProfile: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BrandMark()
        Text(
            "Tu comunidad comienza aquí",
            modifier = Modifier.padding(top = 22.dp),
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            "Esta es una vista previa. En la siguiente etapa conectaremos tu cuenta, perfiles y descubrimiento con Supabase.",
            modifier = Modifier.padding(top = 12.dp),
            color = Muted,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )
        PrimaryAction("Mi perfil", onOpenProfile)
        TextButton(onClick = onLogout, modifier = Modifier.padding(top = 18.dp)) {
            Text("Volver al inicio", color = Accent)
        }
    }
}
