package com.mapapp.data.model

/**
 * Location - User's current location
 */
data class Location(
    val latitude: Double,
    val longitude: Double
)

/**
 * Place - Nearby place of interest
 */
data class Place(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val distance: Float // in meters
)
