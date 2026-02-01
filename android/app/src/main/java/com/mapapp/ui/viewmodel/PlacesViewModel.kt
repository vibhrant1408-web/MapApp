package com.mapapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mapapp.data.model.Location
import com.mapapp.data.model.Place
import com.mapapp.data.repository.PlacesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * UI State - Immutable state representation for the map screen
 */
data class PlacesUiState(
    val places: List<Place> = emptyList(),
    val currentLocation: Location? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)

/**
 * MVVM ViewModel
 * Handles all business logic and state management
 * UI layer (React Native) only receives data and doesn't manage logic
 */
class PlacesViewModel(private val repository: PlacesRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(PlacesUiState())
    val uiState: StateFlow<PlacesUiState> = _uiState.asStateFlow()

    /**
     * Business Logic: Load nearby places
     * Step 1: Fetch current location
     * Step 2: Fetch nearby places from API
     * Step 3: Update UI state with results
     */
    fun loadPlaces() {
        viewModelScope.launch {
            _uiState.value = PlacesUiState(isLoading = true)

            try {
                // Get current location
                val locationResult = repository.getCurrentLocation()
                val currentLocation = locationResult.getOrNull()

                if (currentLocation == null) {
                    _uiState.value = PlacesUiState(
                        error = "Unable to get location. Check permissions."
                    )
                    return@launch
                }

                // Get nearby places
                val placesResult = repository.getNearbyPlaces(currentLocation)

                _uiState.value = if (placesResult.isSuccess) {
                    PlacesUiState(
                        places = placesResult.getOrNull() ?: emptyList(),
                        currentLocation = currentLocation
                    )
                } else {
                    PlacesUiState(
                        error = placesResult.exceptionOrNull()?.message ?: "Failed to load places"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = PlacesUiState(
                    error = e.message ?: "Unknown error occurred"
                )
            }
        }
    }
}
