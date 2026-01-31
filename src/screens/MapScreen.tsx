import React, {useEffect, useRef, useState} from 'react';
import {
  StyleSheet,
  View,
  Text,
  TouchableOpacity,
  ActivityIndicator,
  Alert,
  PermissionsAndroid,
  Platform,
} from 'react-native';
import MapView, {Marker, PROVIDER_GOOGLE} from 'react-native-maps';
import {
  SafeAreaProvider,
  useSafeAreaInsets,
} from 'react-native-safe-area-context';
import {NativeModules} from 'react-native';

const {PlacesModule} = NativeModules;

interface Place {
  id: string;
  name: string;
  latitude: number;
  longitude: number;
  distance: number;
}

interface CurrentLocation {
  latitude: number;
  longitude: number;
}

interface MapState {
  places: Place[];
  currentLocation: CurrentLocation | null;
  loading: boolean;
  error: string | null;
  selectedPlace: Place | null;
}

function MapScreen() {
  const mapRef = useRef<MapView>(null);
  const [state, setState] = useState<MapState>({
    places: [],
    currentLocation: null,
    loading: false,
    error: null,
    selectedPlace: null,
  });

  const safeAreaInsets = useSafeAreaInsets();

  useEffect(() => {
    requestLocationPermissionAndLoadPlaces();
  }, []);

  const requestLocationPermissionAndLoadPlaces = async () => {
    try {
      if (Platform.OS === 'android') {
        const granted = await PermissionsAndroid.request(
          PermissionsAndroid.PERMISSIONS.ACCESS_FINE_LOCATION,
        );
        if (granted !== PermissionsAndroid.RESULTS.GRANTED) {
          setState(prev => ({
            ...prev,
            error: 'Location permission denied',
          }));
          return;
        }
      }

      const hasPermission = await PlacesModule.hasLocationPermission();
      if (!hasPermission) {
        await PlacesModule.requestLocationPermission();
      }

      loadPlaces();
    } catch (err) {
      setState(prev => ({
        ...prev,
        error: 'Failed to request permission',
      }));
    }
  };

  const loadPlaces = async () => {
    setState(prev => ({...prev, loading: true, error: null}));

    try {
      const result = await PlacesModule.fetchNearbyPlaces();

      if (result.error) {
        setState(prev => ({
          ...prev,
          loading: false,
          error: result.error,
        }));
        return;
      }

      const places = Array.isArray(result.places) ? result.places : [];
      const currentLocation = result.currentLocation || null;

      setState(prev => ({
        ...prev,
        places,
        currentLocation,
        loading: false,
      }));

      if (currentLocation && mapRef.current) {
        mapRef.current.animateToRegion({
          latitude: currentLocation.latitude,
          longitude: currentLocation.longitude,
          latitudeDelta: 0.05,
          longitudeDelta: 0.05,
        });
      }
    } catch (err) {
      setState(prev => ({
        ...prev,
        loading: false,
        error: 'Failed to load places',
      }));
    }
  };

  const handleMarkerPress = (place: Place) => {
    setState(prev => ({...prev, selectedPlace: place}));
  };

  const formatDistance = (meters: number): string => {
    if (meters < 1000) {
      return `${Math.round(meters)}m`;
    }
    return `${(meters / 1000).toFixed(1)}km`;
  };

  return (
    <SafeAreaProvider>
      <View style={styles.container}>
        {state.error && (
          <View style={styles.errorContainer}>
            <Text style={styles.errorText}>{state.error}</Text>
            <TouchableOpacity
              style={styles.retryButton}
              onPress={loadPlaces}>
              <Text style={styles.retryText}>Retry</Text>
            </TouchableOpacity>
          </View>
        )}

        {state.currentLocation ? (
          <MapView
            ref={mapRef}
            provider={PROVIDER_GOOGLE}
            style={styles.map}
            initialRegion={{
              latitude: state.currentLocation.latitude,
              longitude: state.currentLocation.longitude,
              latitudeDelta: 0.05,
              longitudeDelta: 0.05,
            }}>
            <Marker
              coordinate={{
                latitude: state.currentLocation.latitude,
                longitude: state.currentLocation.longitude,
              }}
              title="Your Location"
              pinColor="blue"
            />

            {state.places.map(place => (
              <Marker
                key={place.id}
                coordinate={{
                  latitude: place.latitude,
                  longitude: place.longitude,
                }}
                title={place.name}
                onPress={() => handleMarkerPress(place)}>
                <View style={styles.customMarker}>
                  <Text style={styles.markerText}>📍</Text>
                </View>
              </Marker>
            ))}
          </MapView>
        ) : (
          <View style={styles.centerContainer}>
            {state.loading ? (
              <>
                <ActivityIndicator size="large" color="#007AFF" />
                <Text style={styles.loadingText}>Loading places...</Text>
              </>
            ) : (
              <>
                <Text style={styles.noLocationText}>
                  Unable to load map
                </Text>
                <TouchableOpacity
                  style={styles.retryButton}
                  onPress={requestLocationPermissionAndLoadPlaces}>
                  <Text style={styles.retryText}>Try Again</Text>
                </TouchableOpacity>
              </>
            )}
          </View>
        )}

        {state.selectedPlace && (
          <View
            style={[
              styles.placeCard,
              {bottom: safeAreaInsets.bottom + 16},
            ]}>
            <View style={styles.cardHeader}>
              <Text style={styles.placeName}>{state.selectedPlace.name}</Text>
              <TouchableOpacity
                onPress={() =>
                  setState(prev => ({...prev, selectedPlace: null}))
                }>
                <Text style={styles.closeButton}>✕</Text>
              </TouchableOpacity>
            </View>
            <Text style={styles.placeDistance}>
              Distance: {formatDistance(state.selectedPlace.distance)}
            </Text>
            <Text style={styles.placeCoords}>
              {state.selectedPlace.latitude.toFixed(6)},{' '}
              {state.selectedPlace.longitude.toFixed(6)}
            </Text>
          </View>
        )}

        <TouchableOpacity
          style={[
            styles.refreshButton,
            {top: safeAreaInsets.top + 16},
          ]}
          onPress={loadPlaces}>
          <Text style={styles.refreshButtonText}>
            {state.loading ? '⟳' : '↻'}
          </Text>
        </TouchableOpacity>
      </View>
    </SafeAreaProvider>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
  },
  map: {
    flex: 1,
  },
  centerContainer: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
    gap: 16,
  },
  errorContainer: {
    position: 'absolute',
    top: 0,
    left: 0,
    right: 0,
    backgroundColor: '#FF3B30',
    padding: 16,
    zIndex: 10,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  errorText: {
    color: '#fff',
    fontSize: 14,
    flex: 1,
  },
  loadingText: {
    fontSize: 16,
    color: '#007AFF',
  },
  noLocationText: {
    fontSize: 16,
    color: '#666',
    marginBottom: 16,
  },
  placeCard: {
    position: 'absolute',
    left: 16,
    right: 16,
    backgroundColor: '#fff',
    borderRadius: 12,
    padding: 16,
    shadowColor: '#000',
    shadowOffset: {width: 0, height: 2},
    shadowOpacity: 0.25,
    shadowRadius: 3,
    elevation: 5,
  },
  cardHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 8,
  },
  placeName: {
    fontSize: 18,
    fontWeight: '600',
    color: '#000',
    flex: 1,
  },
  closeButton: {
    fontSize: 20,
    color: '#999',
  },
  placeDistance: {
    fontSize: 14,
    color: '#666',
    marginBottom: 4,
  },
  placeCoords: {
    fontSize: 12,
    color: '#999',
  },
  customMarker: {
    width: 40,
    height: 40,
    borderRadius: 20,
    backgroundColor: '#FF9500',
    justifyContent: 'center',
    alignItems: 'center',
    borderWidth: 2,
    borderColor: '#fff',
  },
  markerText: {
    fontSize: 20,
  },
  refreshButton: {
    position: 'absolute',
    right: 16,
    backgroundColor: '#007AFF',
    width: 50,
    height: 50,
    borderRadius: 25,
    justifyContent: 'center',
    alignItems: 'center',
    shadowColor: '#000',
    shadowOffset: {width: 0, height: 2},
    shadowOpacity: 0.25,
    shadowRadius: 3,
    elevation: 5,
  },
  refreshButtonText: {
    fontSize: 24,
    color: '#fff',
    fontWeight: 'bold',
  },
  retryButton: {
    backgroundColor: '#007AFF',
    paddingHorizontal: 20,
    paddingVertical: 10,
    borderRadius: 6,
  },
  retryText: {
    color: '#fff',
    fontSize: 14,
    fontWeight: '600',
  },
});

export default MapScreen;
