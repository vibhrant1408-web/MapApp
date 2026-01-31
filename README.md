# Nearby Places Map App

A React Native map application that displays nearby places with proper MVVM architecture on Android.

## Architecture

### MVVM Separation

The project strictly follows MVVM (Model-View-ViewModel) pattern:

#### **Model Layer** (`android/app/src/main/java/com/mapapp/data/model/`)
- `Location`: Represents user's current location
- `Place`: Represents a nearby place with name, coordinates, and distance
- `PlacesResult`: Data container for UI state

#### **Repository Layer** (`android/app/src/main/java/com/mapapp/data/repository/`)
- `PlacesRepository`: Handles all data operations
  - Fetches current location using Android Location APIs
  - Retrieves nearby places (mock data for MVP)
  - Manages permissions checks
  - Performs distance calculations

#### **ViewModel Layer** (`android/app/src/main/java/com/mapapp/ui/viewmodel/`)
- `PlacesViewModel`: Business logic and state management
  - Coordinates data fetching through Repository
  - Exposes state via Kotlin Flow
  - Handles async operations with Coroutines
  - Manages error states

#### **Native Module Layer** (`android/app/src/main/java/com/mapapp/native/`)
- `PlacesNativeModule`: Bridges Android Native code to React Native
- `PlacesPackage`: Registers the native module with React Native
- Methods:
  - `requestLocationPermission()`: Requests runtime location permission
  - `hasLocationPermission()`: Checks current permission status
  - `fetchNearbyPlaces()`: Async data fetch exposed to JavaScript

#### **React Native Layer** (`src/screens/MapScreen.js`)
- `MapScreen`: Handles UI only
- Displays map with user location and nearby place markers
- Shows marker details on tap
- Manages UI state and user interactions
- **No business logic or data manipulation**

## Key Features

- ✅ Google Maps integration with markers
- ✅ Real-time location display (blue marker for user)
- ✅ Nearby places with distance calculation
- ✅ Tap markers to view place details
- ✅ Runtime permission handling
- ✅ Error state handling
- ✅ Async-only operations with Coroutines
- ✅ Clean separation of concerns

## Project Structure

```
MapApp/
├── android/app/src/main/java/com/mapapp/
│   ├── data/
│   │   ├── model/
│   │   │   └── Models.kt              # Data classes
│   │   └── repository/
│   │       └── PlacesRepository.kt    # Data operations
│   ├── ui/
│   │   └── viewmodel/
│   │       └── PlacesViewModel.kt     # Business logic
│   ├── native/
│   │   ├── PlacesNativeModule.kt      # RN bridge
│   │   └── PlacesPackage.kt           # Module registration
│   ├── MainActivity.kt
│   └── MainApplication.kt             # Registers PlacesPackage
├── src/
│   └── screens/
│       └── MapScreen.js               # UI only
├── App.js                             # App entry point
└── android/app/src/main/
    └── AndroidManifest.xml            # Permissions
```

## Android Permissions

Required permissions (declared in AndroidManifest.xml):
- `ACCESS_FINE_LOCATION`: High accuracy location
- `ACCESS_COARSE_LOCATION`: Network-based location
- `INTERNET`: API calls

Runtime permissions requested on app startup.

## Running the App

### Prerequisites
- Node.js >= 20
- Android SDK & NDK configured
- Java 17+
- React Native CLI

### Install Dependencies
```bash
npm install
```

### Run on Android
```bash
npm run android
```

### Start Development Server
```bash
npm start
```

## Async Operations

All long-running operations use Kotlin Coroutines:
- Location fetching happens on `Dispatchers.Default`
- State updates on `Dispatchers.Main`
- React Native calls are non-blocking

## Error Handling

App handles:
- Missing location permissions
- Location service disabled
- API/data fetch failures
- Network errors

Users can retry failed operations.

## Mock Data

For MVP, nearby places use mock data generated around the user's location:
- Central Park
- Local Cafe
- Library
- Market Square
- Sports Complex

## Future Enhancements

- Real API integration (Google Places, OpenStreetMap)
- Multiple marker clustering
- Route navigation
- Place categories/filtering
- Search functionality
- User favorites/bookmarks
