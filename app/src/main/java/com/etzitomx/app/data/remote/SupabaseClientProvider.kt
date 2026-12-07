package com.etzitomx.app.data.remote

import com.etzitomx.app.BuildConfig
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.gotrue.FlowType
import io.github.jan.supabase.gotrue.GoTrue
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage

/**
 * Shared Supabase client for the Android application.
 *
 * The publishable key is loaded from local.properties and is intentionally
 * not committed to the public repository. Never place a service_role/secret
 * key in this Android application.
 */
object SupabaseClientProvider {

    val client by lazy {
        check(BuildConfig.SUPABASE_PUBLISHABLE_KEY.isNotBlank()) {
            "Falta SUPABASE_PUBLISHABLE_KEY en local.properties"
        }

        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
        ) {
            install(GoTrue) {
                flowType = FlowType.PKCE
                scheme = "com.etzitomx.app"
                host = "login-callback"
            }
            install(Postgrest)
            install(Storage)
            install(Realtime)
        }
    }
}
