package com.etzitomx.app.navigation

/**
 * Destinos principales de la aplicación.
 * La navegación actual sigue siendo local/provisional hasta integrar el flujo
 * de autenticación y la sesión real de Supabase.
 */
enum class AppDestination {
    Welcome,
    Login,
    Register,
    Recovery,
    ResetPassword,
    Home,
    Profile,
    PublicProfile,
    Inbox,
    Chat
}
