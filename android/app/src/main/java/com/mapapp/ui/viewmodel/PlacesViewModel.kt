package com.mapapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mapapp.data.model.PlacesResult
import com.mapapp.data.repository.PlacesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class PlacesViewModel(private val repository: PlacesRepository) : ViewModel() {

    private val _placesState = MutableStateFlow<PlacesResult>(PlacesResult())
    val placesState: StateFlow<PlacesResult> = _placesState

    fun loadPlaces() {
        viewModelScope.launch {
            _placesState.value = PlacesResult()

            val locationResult = repository.getCurrentLocation()
            if (locationResult.isFailure) {
                _placesState.value = PlacesResult(error = locationResult.exceptionOrNull()?.message ?: "Unknown error")
                return@launch
            }

            val userLocation = locationResult.getOrNull() ?: run {
                _placesState.value = PlacesResult(error = "Failed to get location")
                return@launch
            }

            val placesResult = repository.getNearbyPlaces(userLocation)
            if (placesResult.isFailure) {
                _placesState.value = PlacesResult(error = placesResult.exceptionOrNull()?.message ?: "Failed to fetch places")
                return@launch
            }

            val places = placesResult.getOrNull() ?: emptyList()
            _placesState.value = PlacesResult(
                places = places,
                currentLocation = userLocation,
                error = null
            )
        }
    }

    fun retry() {
        loadPlaces()
    }
}
