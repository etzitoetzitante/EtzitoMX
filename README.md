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
- Cliente compartido Supabase configurado con Auth PKCE, PostgREST, Storage y Realtime.
- Modelos Kotlin iniciales para perfiles y fotografías alineados con las tablas existentes.
- Permiso de Internet y filtro Android para el callback de autenticación.
- Navegación inicial separada en `AppDestination` (todavía provisional).
- Primera interfaz Compose: bienvenida, inicio de sesión, registro y recuperación de acceso (prototipo visual).
- Proyecto Supabase creado y tablas base configuradas.
- Pantalla inicial de perfil conectada a repositorios Supabase para consultar y editar el perfil, administrar fotografías y generar URLs firmadas temporales.
- Registro, inicio de sesión, solicitud de recuperación por correo y cierre de sesión conectados al proveedor Email de Supabase Auth. El acceso depende de confirmar el correo cuando la confirmación está activada.
- Flujo inicial de restablecimiento de contraseña: el correo redirige al callback Android con `mode=recovery`, se muestra una pantalla para definir y confirmar la nueva contraseña y se actualiza mediante Supabase Auth.
- Pendiente: probar integralmente el enlace de recuperación, el intercambio PKCE y el cambio de contraseña en Android.

## Módulos previstos
- Autenticación por correo y contraseña con verificación de correo.
- Perfiles y fotografías.
- Descubrimiento con ubicación opcional.
- Favoritos y bloqueos.
- Conversaciones y mensajes en tiempo real.
- Denuncias y herramientas de seguridad.

## Desarrollo
El proyecto está pensado para trabajarse desde Android con CodeAssist. Clona este repositorio y abre la carpeta raíz que contiene `settings.gradle.kts`.

### Configuración local de Supabase
1. Crea un archivo `local.properties` en la raíz del proyecto (junto a `settings.gradle.kts`).
2. Añade la URL del proyecto y su clave **publishable**:

```properties
SUPABASE_URL=https://jbiytzqfhzvfsexjncyd.supabase.co
SUPABASE_PUBLISHABLE_KEY=sb_publishable_TU_CLAVE
```

3. Sustituye el valor de ejemplo por la clave publishable de Supabase.

Este archivo está excluido de Git mediante `.gitignore`. La clave publishable está diseñada para aplicaciones cliente, pero la seguridad de los datos depende de RLS. Nunca uses aquí una clave `service_role` o `sb_secret_...`.

### Estructura inicial
- `data/remote/SupabaseClientProvider.kt`: cliente compartido de Supabase con Auth PKCE, PostgREST, Storage y Realtime.
- `data/model/ProfileDto.kt`: modelo que refleja la tabla `public.profiles`.
- `data/model/PhotoDto.kt`: modelo que refleja la tabla `public.photos`.
- `data/model/AuthenticatedUser.kt`: modelo mínimo del usuario autenticado.
- `data/repository/`: contratos e implementaciones Supabase para usuario/sesión, perfiles y metadatos de fotografías.
- `data/repository/SupabaseProfilePhotoStorageRepository.kt`: carga, URL firmada temporal y borrado de imágenes en el bucket privado `profile-photos`; valida que la sesión sea propietaria de la carpeta.
- `data/repository/ProfilePhotoUploadCoordinator.kt`: coordina la subida en Storage con el registro en `photos` y limpia el objeto si falla el registro.
- `data/local/ProfilePhotoUriReader.kt` y `ui/components/ProfilePhotoPickerButton.kt`: selector del sistema Android y lectura/validación de imágenes fuera del hilo principal.
- `navigation/AppDestination.kt`: destinos iniciales de la interfaz.
- `ui/profile/MyProfileScreen.kt`: pantalla de perfil propio, edición, galería privada y acciones de administración.
- `data/repository/SupabaseAuthRepository.kt`: operaciones de registro, acceso, recuperación y cierre de sesión.
- El manifiesto declara acceso a Internet y el callback `com.etzitomx.app://login-callback`; `MainActivity` entrega los enlaces entrantes al SDK.

## Seguridad y privacidad
- La aplicación será exclusivamente para mayores de 18 años.
- La ubicación será opcional y no se mostrará la ubicación exacta de una persona.
- Las tablas expuestas deben conservar Row Level Security (RLS).
- Nunca incluir claves `service_role` ni secretos de Supabase en la aplicación Android.
- Las claves públicas/publishable no sustituyen las políticas RLS.

## Próximos pasos
1. Validar la estructura Gradle y la interfaz en CodeAssist.
2. Probar el flujo de recuperación de contraseña, el callback PKCE y el cambio de contraseña desde Android.
3. Verificar el alta automática del registro `profiles` después de confirmar el correo y completar el perfil inicial.
4. Añadir compresión/redimensionado de imágenes antes de subirlas y probar el flujo desde Android.
5. Implementar descubrimiento consumiendo los perfiles públicos y respetando bloqueos/privacidad.
6. Implementar conversaciones y mensajes con Realtime.
