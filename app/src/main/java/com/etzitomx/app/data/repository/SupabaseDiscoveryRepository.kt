package com.etzitomx.app.data.repository

import com.etzitomx.app.data.model.NearbyProfileDto
import com.etzitomx.app.data.remote.SupabaseClientProvider
import io.github.jan.supabase.SupabaseClient
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SupabaseDiscoveryRepository(
    private val supabase: SupabaseClient = SupabaseClientProvider.client
) {
    suspend fun updateMyLocation(latitude: Double, longitude: Double) {
        require(latitude in -90.0..90.0 && longitude in -180.0..180.0) {
            "La ubicación recibida no es válida."
        }
        supabase.postgrest.rpc(
            function = "set_my_discovery_location",
            parameters = buildJsonObject {
                put("p_latitude", latitude)
                put("p_longitude", longitude)
            }
        )
    }

    suspend fun clearMyLocation() {
        supabase.postgrest.rpc("clear_my_discovery_location")
    }

    suspend fun getNearbyProfiles(radiusKm: Int): List<NearbyProfileDto> {
        val safeRadius = radiusKm.coerceIn(1, 50)
        return supabase.postgrest.rpc(
            function = "discover_nearby_profiles",
            parameters = buildJsonObject {
                put("p_radius_meters", safeRadius * 1000)
                put("p_limit", 40)
            }
        ).decodeList<NearbyProfileDto>()
    }
}
