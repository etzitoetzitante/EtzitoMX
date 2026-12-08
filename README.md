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
- Primera interfaz Compose: bienvenida, inicio de sesión, registro y recuperación de acceso.
- Proyecto Supabase creado y tablas base configuradas con RLS habilitado.
- Pantalla inicial de perfil conectada a repositorios Supabase para consultar y editar el perfil, administrar fotografías y generar URLs firmadas temporales.
- Registro, inicio de sesión, solicitud de recuperación por correo y cierre de sesión conectados al proveedor Email de Supabase Auth. El acceso depende de confirmar el correo cuando la confirmación está activada.
- El trigger de Supabase crea el registro `profiles` al crear el usuario de Auth y copia el nombre para mostrar desde los metadatos de registro (máximo 60 caracteres).
- Flujo inicial de restablecimiento de contraseña: el correo redirige al callback Android con `mode=recovery`, se muestra una pantalla para definir y confirmar la nueva contraseña y se actualiza mediante Supabase Auth.
- Validación del repositorio de autenticación: normaliza correo/nombre y aplica límites básicos de longitud.
- Pantalla principal de descubrimiento conectada a Supabase: lista perfiles visibles, búsqueda local por nombre/usuario/descripción y filtros de radio cercano (5, 10 y 25 km).
- Las tarjetas de Descubrir cargan la primera fotografía visible de cada perfil desde el bucket privado mediante URL firmada temporal; si no hay foto disponible, muestran la inicial del nombre.
- Vista pública de perfiles: al tocar una tarjeta se consultan los datos y las fotos visibles del perfil; las imágenes privadas se muestran mediante URLs firmadas temporales.
- Favoritos conectados a la tabla `favorites`, con operaciones limitadas por las políticas RLS al usuario autenticado.
- Acción «Mensaje» que busca o crea una conversación y abre el chat privado. La bandeja «Mensajes» muestra los contactos, la última comunicación, la fecha y la foto visible; se actualiza al recibir mensajes nuevos. Los mensajes se guardan en `messages` y se reciben en tiempo real mediante Supabase Realtime; RLS limita el acceso a los participantes y bloqueos.
- Ubicación cercana opcional: solo se solicita al pulsar «Cerca de mí», se almacena en un esquema privado, se redondea aproximadamente a 100 m y la consulta solo devuelve rangos de distancia, nunca coordenadas. La búsqueda ignora ubicaciones con más de 24 horas.
- Pendiente: probar integralmente el registro, enlace de recuperación, intercambio PKCE y cambio de contraseña en Android. El proyecto todavía no se ha compilado ni probado en CodeAssist.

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
- `ui/profile/PublicProfileScreen.kt`: perfil público, galería de fotos visibles, favoritos e inicio/preparación de conversación.
- `data/repository/SupabaseSocialRepository.kt`: favoritos y búsqueda/creación de conversaciones.
- `data/repository/SupabaseChatRepository.kt`: carga de los últimos 100 mensajes y envío de mensajes privados.
- `ui/chat/ChatScreen.kt`: interfaz del chat con actualización mediante Supabase Realtime.
- `data/repository/SupabaseInboxRepository.kt`: reúne conversaciones, último mensaje y datos públicos del contacto.
- `ui/chat/InboxScreen.kt`: bandeja de conversaciones con fotos visibles y actualización en tiempo real.
- `data/repository/SupabaseAuthRepository.kt`: operaciones de registro, acceso, recuperación y cierre de sesión con validación de entradas.
- `data/repository/SupabaseDiscoveryRepository.kt`: RPC para guardar/eliminar la ubicación propia y consultar perfiles cercanos.
- `data/model/NearbyProfileDto.kt`: respuesta de perfiles cercanos con etiqueta de distancia aproximada.
- `data/location/AndroidLocationProvider.kt`: obtiene una ubicación puntual del dispositivo; no realiza seguimiento en segundo plano.
- `ui/discovery/DiscoveryScreen.kt`: feed, búsqueda, filtros de radio y fotografías de perfil en las tarjetas.
- `supabase/migrations/`: scripts SQL versionados para reproducir cambios de base de datos.
- El manifiesto declara acceso a Internet, permisos de ubicación en primer plano (solicitados solo al activar la búsqueda cercana) y el callback `com.etzitomx.app://login-callback`; `MainActivity` entrega los enlaces entrantes al SDK.

## Seguridad y privacidad
- La aplicación será exclusivamente para mayores de 18 años.
- La ubicación será opcional y solo se solicita al activar «Cerca de mí»; no se solicita permiso de ubicación al iniciar la app.
- No se solicita ubicación en segundo plano. Las coordenadas se redondean antes de guardarse en el esquema privado y no se devuelven a otros usuarios; la interfaz muestra rangos aproximados.
- La búsqueda cercana ignora ubicaciones con más de 24 horas. Los registros vencidos se limpian al guardar una nueva ubicación; el usuario también puede borrar el suyo inmediatamente desde descubrimiento. Una tarea periódica de limpieza física queda pendiente.
- Las tablas expuestas deben conservar Row Level Security (RLS).
- Los metadatos editables del usuario solo se usan como datos de perfil; nunca para conceder permisos.
- Nunca incluir claves `service_role` ni secretos de Supabase en la aplicación Android.
- Las claves públicas/publishable no sustituyen las políticas RLS.

## Próximos pasos
1. Clonar el repositorio en CodeAssist desde Android y validar la estructura Gradle.
2. Probar el registro y confirmar que el nombre se guarda en `profiles`.
3. Probar el flujo de recuperación, callback PKCE y cambio de contraseña.
4. Probar en Android los permisos de ubicación aproximada, la búsqueda cercana y la desactivación.
5. Añadir fotografías visibles a las tarjetas de descubrimiento.
6. Añadir compresión/redimensionado de imágenes antes de subirlas y probar el flujo desde Android.
7. Probar el chat con dos cuentas reales y validar el envío/recepción en tiempo real.
8. Probar la bandeja de mensajes y su actualización en tiempo real con dos cuentas.
9. Añadir paginación histórica y optimizar la consulta de conversaciones.
10. Configurar Firebase Cloud Messaging solo como transporte de notificaciones push; Supabase seguirá siendo el backend y la fuente de datos.

## Base de datos
La migración `supabase/migrations/20261207180000_handle_new_user_display_name.sql` documenta la función que crea el perfil y copia el nombre para mostrar. La migración `supabase/migrations/20261207193000_optional_discovery_location.sql` crea el almacenamiento privado de ubicaciones y las funciones seguras de descubrimiento cercano. Ambos cambios fueron aplicados y verificados en el proyecto Supabase conectado. La tabla de ubicación está en el esquema privado, tiene RLS y no concede lectura directa a clientes; las funciones públicas son invoker y delegan la operación a funciones internas protegidas. Nota: estas migraciones complementan el esquema base que ya existe en el proyecto actual; todavía falta versionar en una migración inicial todas las tablas y políticas originales antes de poder reconstruir una base completamente vacía solo desde GitHub. La migración `supabase/migrations/20261207201500_secure_chat_access.sql` agrega unicidad al par de participantes, limita permisos de las tablas de chat y aplica políticas de lectura que ocultan conversaciones cuando existe un bloqueo y permite consultar el perfil del otro participante dentro de una conversación aunque no aparezca en Descubrir. La migración `supabase/migrations/20261207213000_conversation_unread_counts.sql` agrega marcadores de lectura por usuario, RLS y funciones seguras para contar y marcar mensajes no leídos.


## Chat privado

- La acción **Mensaje** desde un perfil abre la conversación privada.
- Los indicadores de mensajes no leídos usan `public.conversation_reads`; cada usuario solo puede leer y actualizar su propio marcador de lectura. Las funciones `get_my_unread_counts` y `mark_conversation_read` aplican permisos de participante y bloqueos.
- Los mensajes se guardan en `public.messages` y se consultan por conversación.
- Supabase Realtime escucha inserciones de mensajes para actualizar la pantalla sin recargar manualmente.
- La base de datos limita lectura y escritura a los participantes mediante RLS; si cualquiera bloquea al otro, la conversación y su historial dejan de ser visibles.
- El acceso anónimo a `conversations` y `messages` fue revocado; el cliente autenticado solo recibe permisos de lectura e inserción.
- Un índice único sobre `(user_one_id, user_two_id)` evita conversaciones duplicadas para el par ordenado de usuarios.
- La pantalla carga hasta los últimos 100 mensajes; paginación histórica, indicadores de lectura, adjuntos, notificaciones push y lista de conversaciones quedan para etapas posteriores.
- Pendiente: compilar y probar con dos cuentas reales en dispositivos/sesiones distintas; la integración todavía no se ha validado en CodeAssist. Las notificaciones push aún requieren registrar el paquete Android `com.etzitomx.app` en un proyecto Firebase, incorporar `google-services.json` y configurar las credenciales FCM como secretos de Supabase (nunca en GitHub ni en la APK).
