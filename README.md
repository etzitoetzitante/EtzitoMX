# EtzitoMX

EtzitoMX es una aplicación social para conectar personas adultas (+18), con enfoque en privacidad, seguridad y control del usuario.

## Plataforma
- Android nativo
- Kotlin
- Jetpack Compose
- Material 3
- Identificador: `com.etzitomx.app`
- Backend: Supabase (Auth, PostgreSQL, Storage y Realtime)

## Estado del proyecto
- Estructura inicial Android creada.
- Primera interfaz Compose: bienvenida, inicio de sesión, registro y recuperación de acceso (prototipo visual).
- Proyecto Supabase creado y tablas base configuradas.
- La autenticación y las pantallas todavía no están conectadas entre sí.
- No se debe tratar la navegación de demostración como un inicio de sesión real.

## Módulos previstos
- Autenticación por correo y contraseña con verificación de correo.
- Perfiles y fotografías.
- Descubrimiento con ubicación opcional.
- Favoritos y bloqueos.
- Conversaciones y mensajes en tiempo real.
- Denuncias y herramientas de seguridad.

## Desarrollo
El proyecto está pensado para trabajarse desde Android con CodeAssist. Clona este repositorio y abre la carpeta raíz que contiene `settings.gradle.kts`.

## Seguridad y privacidad
- La aplicación será exclusivamente para mayores de 18 años.
- La ubicación será opcional y no se mostrará la ubicación exacta de una persona.
- Las tablas expuestas deben conservar Row Level Security (RLS).
- Nunca incluir claves `service_role` ni secretos de Supabase en la aplicación Android.
- Las claves públicas/publishable no sustituyen las políticas RLS.

## Próximos pasos
1. Validar la estructura Gradle y la interfaz en CodeAssist.
2. Integrar Supabase Auth con el SDK Kotlin estable.
3. Conectar registro, inicio de sesión, cierre de sesión y recuperación de contraseña.
4. Conectar perfiles, Storage y Realtime.
