package com.mapapp.data.model

data class Location(
    val latitude: Double,
    val longitude: Double
)

data class Place(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val distance: Float
)

data class PlacesResult(
    val places: List<Place> = emptyList(),
    val currentLocation: Location? = null,
    val error: String? = null
)
