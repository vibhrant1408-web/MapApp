package com.mapapp.data.repository

import android.content.Context
import android.location.LocationManager
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.mapapp.data.model.Location
import com.mapapp.data.model.Place
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Repository - Handles data fetching (location + nearby places)
 * Fetches real nearby places from Overpass API (OpenStreetMap) for India
 */
class PlacesRepository(private val context: Context) {

    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    /**
     * Get current device location
     * Returns mock location when permission denied or location unavailable
     */
    suspend fun getCurrentLocation(): Result<Location> = withContext(Dispatchers.Default) {
        return@withContext try {
            val location = if (hasLocationPermission()) {
                getDeviceLocation() ?: getMockLocation()
            } else {
                getMockLocation()
            }
            Result.success(location)
        } catch (e: Exception) {
            Result.success(getMockLocation())
        }
    }

    /**
     * Fetch nearby places from Overpass API (OpenStreetMap)
     * Searches for amenities, shops, and points of interest near user location
     * Returns real data from India
     */
    suspend fun getNearbyPlaces(userLocation: Location): Result<List<Place>> = withContext(Dispatchers.Default) {
        return@withContext try {
            val places = mutableListOf<Place>()
            val radius = 1000 // 1km radius
            val bbox = getBoundingBox(userLocation, radius)
            
            // Query Overpass API for nearby amenities
            val query = buildOverpassQuery(bbox)
            val url = "https://overpass-api.de/api/interpreter?data=${java.net.URLEncoder.encode(query, "UTF-8")}"
            
            try {
                val response = URL(url).readText()
                val nodes = parseOverpassResponse(response)
                
                nodes.take(5).forEachIndexed { index, node ->
                    val distance = calculateDistance(
                        userLocation.latitude, userLocation.longitude,
                        node["lat"] as Double, node["lon"] as Double
                    )
                    places.add(
                        Place(
                            id = (index + 1).toString(),
                            name = node["name"] as? String ?: "Place ${index + 1}",
                            latitude = node["lat"] as Double,
                            longitude = node["lon"] as Double,
                            distance = distance
                        )
                    )
                }
            } catch (e: Exception) {
                // Fallback to nearby mock places if API fails
                places.addAll(getMockNearbyPlaces(userLocation))
            }
            
            if (places.isEmpty()) {
                Result.success(getMockNearbyPlaces(userLocation))
            } else {
                Result.success(places)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    private fun buildOverpassQuery(bbox: String): String {
        return """
            [bbox:${bbox}];
            (
              node["amenity"];
              node["shop"];
              node["tourism"];
            );
            out geom center 5;
        """.trimIndent()
    }
    
    private fun getBoundingBox(location: Location, radiusMeters: Int): String {
        val latChange = radiusMeters / 111000.0
        val lonChange = radiusMeters / (111000.0 * cos(Math.toRadians(location.latitude)))
        
        val south = location.latitude - latChange
        val north = location.latitude + latChange
        val west = location.longitude - lonChange
        val east = location.longitude + lonChange
        
        return "$south,$west,$north,$east"
    }
    
    private fun parseOverpassResponse(json: String): List<Map<String, Any>> {
        val places = mutableListOf<Map<String, Any>>()
        try {
            val root = JSONObject(json)
            val elements = root.getJSONArray("elements")
            
            for (i in 0 until elements.length()) {
                val element = elements.getJSONObject(i)
                val tags = element.optJSONObject("tags") ?: continue
                val name = tags.optString("name") ?: tags.optString("amenity") ?: "Nearby Place"
                
                val lat = element.optDouble("lat")
                val lon = element.optDouble("lon")
                
                if (lat != 0.0 && lon != 0.0) {
                    places.add(mapOf(
                        "name" to name,
                        "lat" to lat,
                        "lon" to lon
                    ))
                }
            }
        } catch (e: Exception) {
            // JSON parsing failed, return empty list
        }
        return places
    }
    
    private fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val R = 6371000 // Earth radius in meters
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (R * c).toFloat()
    }
    
    private fun getMockNearbyPlaces(userLocation: Location): List<Place> {
        return listOf(
            Place("1", "Coffee Shop", userLocation.latitude + 0.005, userLocation.longitude + 0.005, 500f),
            Place("2", "Restaurant", userLocation.latitude - 0.005, userLocation.longitude + 0.008, 750f),
            Place("3", "Shopping Mall", userLocation.latitude + 0.008, userLocation.longitude - 0.006, 1100f),
            Place("4", "Hospital", userLocation.latitude - 0.006, userLocation.longitude - 0.007, 850f),
            Place("5", "Park", userLocation.latitude + 0.003, userLocation.longitude - 0.003, 600f)
        )
    }

    private fun getDeviceLocation(): Location? {
        return try {
            val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            providers.firstNotNullOfOrNull { provider ->
                try {
                    @Suppress("MissingPermission")
                    if (locationManager.isProviderEnabled(provider)) {
                        locationManager.getLastKnownLocation(provider)?.let {
                            Location(it.latitude, it.longitude)
                        }
                    } else null
                } catch (e: Exception) {
                    null
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun getMockLocation(): Location {
        return Location(28.7041, 77.1025) // Delhi, India
    }

    private fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }
}
