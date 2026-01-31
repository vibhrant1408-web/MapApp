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
import com.mapapp.data.model.Place
import com.mapapp.data.repository.PlacesRepository
import com.mapapp.ui.viewmodel.PlacesViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class PlacesNativeModule(reactContext: ReactApplicationContext) : ReactContextBaseJavaModule(reactContext) {

    private val viewModel: PlacesViewModel
    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private val REQUEST_CODE_LOCATION = 100

    init {
        val repository = PlacesRepository(reactContext)
        viewModel = PlacesViewModel(repository)
    }

    override fun getName(): String = "PlacesModule"

    @ReactMethod
    fun requestLocationPermission(promise: Promise) {
        try {
            val activity = this.reactApplicationContext.currentActivity as? Activity
            if (activity != null) {
                ActivityCompat.requestPermissions(
                    activity,
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                    REQUEST_CODE_LOCATION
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

    @ReactMethod
    fun fetchNearbyPlaces(promise: Promise) {
        scope.launch {
            try {
                viewModel.placesState.collect { result ->
                    val map = WritableNativeMap().apply {
                        putArray("places", placesListToArray(result.places))
                        if (result.currentLocation != null) {
                            putMap("currentLocation", mapOf(
                                "latitude" to result.currentLocation.latitude,
                                "longitude" to result.currentLocation.longitude
                            ).toWritableMap())
                        }
                        if (result.error != null) {
                            putString("error", result.error)
                        }
                    }
                    promise.resolve(map)
                }
            } catch (e: Exception) {
                promise.reject("ERROR", e.message ?: "Unknown error")
            }
        }
        viewModel.loadPlaces()
    }

    private fun placesListToArray(places: List<Place>): WritableArray {
        val array = WritableNativeArray()
        places.forEach { place ->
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
