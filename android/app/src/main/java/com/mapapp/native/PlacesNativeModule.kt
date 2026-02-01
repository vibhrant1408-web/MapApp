package com.mapapp.native

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.bridge.WritableArray
import com.facebook.react.bridge.WritableMap
import com.facebook.react.bridge.WritableNativeArray
import com.facebook.react.bridge.WritableNativeMap
import com.mapapp.data.repository.PlacesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Native Module - Bridge between React Native and Android Native Code
 * Only exposes data fetching methods, no business logic
 */
class PlacesNativeModule(reactContext: ReactApplicationContext) : ReactContextBaseJavaModule(reactContext) {

    private val repository = PlacesRepository(reactContext)
    private val scope = CoroutineScope(Dispatchers.Main + Job())

    override fun getName(): String = "PlacesModule"

    /**
     * Main method - Fetch nearby places
     * Calls repository to get location + places
     * Returns data to React Native
     */
    @ReactMethod
    fun fetchNearbyPlaces(promise: Promise) {
        scope.launch {
            try {
                // Get current location
                val locationResult = repository.getCurrentLocation()
                val currentLocation = locationResult.getOrNull()

                if (currentLocation == null) {
                    promise.reject("LOCATION_ERROR", "Unable to get location")
                    return@launch
                }

                // Get nearby places
                val placesResult = repository.getNearbyPlaces(currentLocation)

                if (placesResult.isFailure) {
                    promise.reject("PLACES_ERROR", placesResult.exceptionOrNull()?.message ?: "Failed to load places")
                    return@launch
                }

                // Build response map
                val places = placesResult.getOrNull() ?: emptyList()
                val response = WritableNativeMap().apply {
                    putArray("places", places.toWritableArray())
                    putMap("currentLocation", mapOf(
                        "latitude" to currentLocation.latitude,
                        "longitude" to currentLocation.longitude
                    ).toWritableMap())
                }
                promise.resolve(response)
            } catch (e: Exception) {
                promise.reject("ERROR", e.message ?: "Unknown error")
            }
        }
    }

    @ReactMethod
    fun requestLocationPermission(promise: Promise) {
        try {
            val activity = reactApplicationContext.currentActivity as? Activity
            if (activity != null) {
                ActivityCompat.requestPermissions(
                    activity,
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                    100
                )
            }
            promise.resolve(true)
        } catch (e: Exception) {
            promise.reject("ERROR", e.message ?: "Unknown error")
        }
    }

    @ReactMethod
    fun hasLocationPermission(promise: Promise) {
        val hasPermission = ContextCompat.checkSelfPermission(
            reactApplicationContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        promise.resolve(hasPermission)
    }

    private fun List<com.mapapp.data.model.Place>.toWritableArray(): WritableArray {
        val array = WritableNativeArray()
        forEach { place ->
            array.pushMap(mapOf(
                "id" to place.id,
                "name" to place.name,
                "latitude" to place.latitude,
                "longitude" to place.longitude,
                "distance" to place.distance.toDouble()
            ).toWritableMap())
        }
        return array
    }

    private fun Map<String, Any?>.toWritableMap(): WritableMap {
        val map = WritableNativeMap()
        forEach { (key, value) ->
            when (value) {
                is String -> map.putString(key, value)
                is Int -> map.putInt(key, value)
                is Double -> map.putDouble(key, value)
                is Float -> map.putDouble(key, value.toDouble())
                is Boolean -> map.putBoolean(key, value)
                else -> map.putNull(key)
            }
        }
        return map
    }
}
