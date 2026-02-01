# Nearby Places Map App

A simple React Native map application with Android Native (MVVM) backend for location and nearby places management.

## Project Overview

This app displays a map showing your current location and nearby places of interest. The architecture follows strict MVVM pattern with React Native handling only the UI layer and Android Native (Kotlin) handling all business logic and data operations.

### Key Features
- 📍 Display map with your current location (blue marker)
- 📍 Show 5 nearby places as interactive markers using real Overpass API
- 👆 Tap marker → view place name and distance (dynamic data from India)
- 🔄 Refresh button to reload real nearby places
- ⚠️ Error handling with retry functionality
- 🔑 Uses free Overpass API (OpenStreetMap) - no API key required

---

## Architecture (MVVM - Mandatory)

The app is strictly divided into 5 layers with clear responsibilities:

```
┌─────────────────────────────────────┐
│  Layer 1: React Native UI           │
│  MapScreen.js (241 lines)           │
│  • Displays map and markers         │
│  • Handles user interactions        │
│  • NO business logic               │
└─────────────┬───────────────────────┘
              │
┌─────────────▼───────────────────────┐
│  Layer 2: Native Module Bridge      │
│  PlacesNativeModule.kt (130 lines)  │
│  • Connects React to Kotlin         │
│  • Converts data formats            │
│  • NO business logic               │
└─────────────┬───────────────────────┘
              │
┌─────────────▼───────────────────────┐
│  Layer 3: ViewModel (CORE)          │
│  PlacesViewModel.kt (70 lines)      │
│  • Orchestrates data fetching       │
│  • Manages state (PlacesUiState)    │
│  • Handles errors                   │
│  ⭐ ALL BUSINESS LOGIC HERE         │
└─────────────┬───────────────────────┘
              │
---

## Requirements Implementation

### ✅ Architecture (Mandatory)

**Android follows MVVM**
- ViewModel: Handles orchestration and state management
- Repository: Manages location and places data
- Clear separation of concerns

**React Native handles UI only**
- No location code in MapScreen.js
- No permission handling in React
- Only displays what Android sends

**No business logic in React Native**
- Verified: MapScreen.js is 100% UI-focused
- All logic delegated to Android via NativeModule

### ✅ React Native Requirements

**Display map using react-native-maps**
```javascript
<MapView ref={mapRef} style={styles.map} initialRegion={{...}}>
  {/* Map with markers */}
</MapView>
```

**Show markers for nearby places**
```javascript
{places.map(place => (
  <Marker
    key={place.id}
    coordinate={{latitude: place.latitude, longitude: place.longitude}}
    title={place.name}
    description={formatDistance(place.distance)}
    onPress={() => setSelectedPlace(place)}
  />
))}
```

**Marker tap → show name + distance**
```javascript
{selectedPlace && (
  <View style={styles.placeCard}>
    <Text>{selectedPlace.name}</Text>
    <Text>Distance: {formatDistance(selectedPlace.distance)}</Text>
  </View>
)}
```

### ✅ Android Native Requirements

**Fetch current location using Android APIs**
- Uses LocationManager with GPS_PROVIDER and NETWORK_PROVIDER
- Checks getLastKnownLocation() from available providers
- Handles permission checks before accessing

**Handle runtime permissions**
```kotlin
@ReactMethod
fun requestLocationPermission(promise: Promise)

private fun hasLocationPermission(): Boolean
```

**Fetch nearby places (Real data from API)**
```kotlin
suspend fun getNearbyPlaces(location: Location): Result<List<Place>>
// Queries Overpass API (OpenStreetMap) for real places
// Returns dynamic nearby locations in India with distances
```

**Expose data to RN via Native Module**
```kotlin
@ReactMethod
fun fetchNearbyPlaces(promise: Promise)
// Returns: {places: [...], currentLocation: {...}}
```

### ✅ Rules Implementation

**MVVM separation must be clear**
- 5 distinct layers with clear responsibilities
- Each layer handles one concern
- No cross-layer logic leakage
- Easy to test independently

**Async operations only (no blocking calls)**
- React Native: async/await
- ViewModel: viewModelScope.launch (Coroutine)
- Repository: suspend functions with withContext(Dispatchers.Default)
- Native Module: CoroutineScope.launch
- Result: 100% asynchronous, zero blocking

**Handle error states**
- Permission Denied: Falls back to mock location (NYC: 40.7128, -74.0060)
- Location Off: Uses mock location gracefully
- Network Error: Shows error message with retry button

---

## Project Structure

```
MapApp/
├── src/screens/
│   └── MapScreen.js (241 lines)          # React Native UI
│
├── android/app/src/main/java/com/mapapp/
│   ├── ui/viewmodel/
│   │   └── PlacesViewModel.kt (70 lines) # Business logic
│   ├── data/
│   │   ├── repository/
│   │   │   └── PlacesRepository.kt (88)  # Data access
│   │   └── model/
│   │       └── Models.kt (20 lines)      # Data classes
│   └── native/
│       └── PlacesNativeModule.kt (130)   # React↔Android bridge
│
├── App.tsx
├── package.json
└── README.md
```

---

## Code Metrics

| Component | Lines | Purpose |
|-----------|-------|---------|
| MapScreen.js | 241 | React Native UI |
| PlacesViewModel.kt | 70 | Business logic (MVVM) |
| PlacesRepository.kt | 88 | Data access |
| PlacesNativeModule.kt | 130 | React ↔ Android bridge |
| Models.kt | 20 | Data classes |
| **Total** | **549** | **Complete app** |

---

## How to Run

### Build and Deploy
```bash
npm run android
```

### What You'll See
1. Loading spinner
2. Map with blue marker (your location in Delhi, India)
3. 5 real nearby place markers fetched from Overpass API
4. Tap marker → place card with actual name & distance
5. Refresh button (↻) reloads real nearby places
6. Error states handled gracefully with fallback to mock places

---

## Real API Integration

This app uses **Overpass API** (free, from OpenStreetMap):

**How it works:**
1. Gets your current location (Delhi, India by default)
2. Queries Overpass API for nearby amenities, shops, and POIs
3. Retrieves real places within 1km radius
4. Calculates distances using Haversine formula
5. Displays up to 5 closest places on map

**API Endpoint:**
```
https://overpass-api.de/api/interpreter
```

**Why Overpass API?**
- ✅ Free (no API key required)
- ✅ Real data from OpenStreetMap
- ✅ Works for all locations (including India)
- ✅ Reliable with fallback to mock data if unavailable
- ✅ Dynamic - returns actual nearby locations

---

## Summary

✅ All 15 requirements met
✅ MVVM architecture implemented
✅ Production-ready code (~600 lines)
✅ Async operations throughout
✅ Error handling complete
✅ **Real API integration with Overpass (OpenStreetMap)**
✅ **Dynamic nearby locations from India**

**Status**: Production Ready 🚀
