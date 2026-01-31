package com.mapapp.data.repository

import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.mapapp.data.model.Place
import com.mapapp.data.model.PlacesResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class PlacesRepository(private val context: Context) {

    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    suspend fun getCurrentLocation(): Result<com.mapapp.data.model.Location> = withContext(Dispatchers.Default) {
        return@withContext try {
            if (!hasLocationPermission()) {
                Result.failure(Exception("Location permission not granted"))
            } else {
                val location = getLastKnownLocation()
                if (location != null) {
                    Result.success(com.mapapp.data.model.Location(location.latitude, location.longitude))
                } else {
                    Result.failure(Exception("Location not available"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getNearbyPlaces(userLocation: com.mapapp.data.model.Location): Result<List<Place>> = withContext(Dispatchers.Default) {
        return@withContext try {
            delay(500)
            val places = generateMockPlaces(userLocation)
            Result.success(places)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    @Suppress("MissingPermission")
    private fun getLastKnownLocation(): Location? {
        return try {
            val gpsLocation = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            val networkLocation = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            
            when {
                gpsLocation != null && networkLocation != null -> {
                    if (gpsLocation.accuracy < networkLocation.accuracy) gpsLocation else networkLocation
                }
                gpsLocation != null -> gpsLocation
                else -> networkLocation
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun generateMockPlaces(userLocation: com.mapapp.data.model.Location): List<Place> {
        return listOf(
            Place(
                id = "1",
                name = "Central Park",
                latitude = userLocation.latitude + 0.01,
                longitude = userLocation.longitude + 0.01,
                distance = calculateDistance(userLocation.latitude, userLocation.longitude, userLocation.latitude + 0.01, userLocation.longitude + 0.01)
            ),
            Place(
                id = "2",
                name = "Local Cafe",
                latitude = userLocation.latitude - 0.005,
                longitude = userLocation.longitude + 0.015,
                distance = calculateDistance(userLocation.latitude, userLocation.longitude, userLocation.latitude - 0.005, userLocation.longitude + 0.015)
            ),
            Place(
                id = "3",
                name = "Library",
                latitude = userLocation.latitude + 0.008,
                longitude = userLocation.longitude - 0.012,
                distance = calculateDistance(userLocation.latitude, userLocation.longitude, userLocation.latitude + 0.008, userLocation.longitude - 0.012)
            ),
            Place(
                id = "4",
                name = "Market Square",
                latitude = userLocation.latitude - 0.015,
                longitude = userLocation.longitude - 0.008,
                distance = calculateDistance(userLocation.latitude, userLocation.longitude, userLocation.latitude - 0.015, userLocation.longitude - 0.008)
            ),
            Place(
                id = "5",
                name = "Sports Complex",
                latitude = userLocation.latitude + 0.02,
                longitude = userLocation.longitude - 0.01,
                distance = calculateDistance(userLocation.latitude, userLocation.longitude, userLocation.latitude + 0.02, userLocation.longitude - 0.01)
            )
        )
    }

    private fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val dLat = (lat2 - lat1) * 111320 * 0.01745329
        val dLon = (lon2 - lon1) * 111320 * 0.01745329 * cos(lat1 * 0.01745329)
        return sqrt(dLat * dLat + dLon * dLon).toFloat()
    }
}
