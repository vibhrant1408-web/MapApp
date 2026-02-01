import React, { useEffect, useRef, useState } from 'react';
import {
  StyleSheet,
  View,
  Text,
  TouchableOpacity,
  ActivityIndicator,
  NativeModules,
} from 'react-native';
import MapView, { Marker } from 'react-native-maps';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

const { PlacesModule } = NativeModules;

/**
 * MapScreen - React Native UI Component
 * Displays map with nearby places markers
 * All business logic is in Android ViewModel
 */
function MapScreen() {
  const mapRef = useRef(null);
  const { top, bottom } = useSafeAreaInsets();
  
  const [places, setPlaces] = useState([]);
  const [currentLocation, setCurrentLocation] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [selectedPlace, setSelectedPlace] = useState(null);

  useEffect(() => {
    fetchPlaces();
  }, []);

  const fetchPlaces = async () => {
    setLoading(true);
    setError(null);
    try {
      const result = await PlacesModule.fetchNearbyPlaces();
      setPlaces(result.places || []);
      setCurrentLocation(result.currentLocation);

      if (result.currentLocation && mapRef.current) {
        mapRef.current.animateToRegion({
          latitude: result.currentLocation.latitude,
          longitude: result.currentLocation.longitude,
          latitudeDelta: 0.05,
          longitudeDelta: 0.05,
        });
      }
    } catch (err) {
      setError(err.message || 'Failed to load places');
    }
    setLoading(false);
  };

  const formatDistance = meters => {
    return meters < 1000 ? `${Math.round(meters)}m` : `${(meters / 1000).toFixed(1)}km`;
  };

  // Loading state
  if (loading) {
    return (
      <View style={styles.centerContainer}>
        <ActivityIndicator size="large" color="#007AFF" />
        <Text style={styles.loadingText}>Loading places...</Text>
      </View>
    );
  }

  // Error state
  if (error) {
    return (
      <View style={styles.centerContainer}>
        <Text style={styles.errorText}>{error}</Text>
        <TouchableOpacity style={styles.retryButton} onPress={fetchPlaces}>
          <Text style={styles.retryText}>Retry</Text>
        </TouchableOpacity>
      </View>
    );
  }

  // Map view with current location and place markers
  if (!currentLocation) {
    return (
      <View style={styles.centerContainer}>
        <Text style={styles.errorText}>No location available</Text>
        <TouchableOpacity style={styles.retryButton} onPress={fetchPlaces}>
          <Text style={styles.retryText}>Try Again</Text>
        </TouchableOpacity>
      </View>
    );
  }

  return (
    <View style={styles.container}>
      <MapView
        ref={mapRef}
        style={styles.map}
        initialRegion={{
          latitude: currentLocation.latitude,
          longitude: currentLocation.longitude,
          latitudeDelta: 0.05,
          longitudeDelta: 0.05,
        }}>
        {/* User location marker */}
        <Marker
          coordinate={{
            latitude: currentLocation.latitude,
            longitude: currentLocation.longitude,
          }}
          title="Your Location"
          pinColor="blue"
        />

        {/* Nearby places markers */}
        {places.map(place => (
          <Marker
            key={place.id}
            coordinate={{
              latitude: place.latitude,
              longitude: place.longitude,
            }}
            title={place.name}
            description={formatDistance(place.distance)}
            onPress={() => setSelectedPlace(place)}
          />
        ))}
      </MapView>

      {/* Selected place card */}
      {selectedPlace && (
        <View style={[styles.placeCard, { bottom: bottom + 16 }]}>
          <Text style={styles.placeName}>{selectedPlace.name}</Text>
          <Text style={styles.placeDistance}>
            Distance: {formatDistance(selectedPlace.distance)}
          </Text>
          <TouchableOpacity
            style={styles.closeButton}
            onPress={() => setSelectedPlace(null)}>
            <Text style={styles.closeButtonText}>Close</Text>
          </TouchableOpacity>
        </View>
      )}

      {/* Refresh button */}
      <TouchableOpacity
        style={[styles.refreshButton, { top: top + 16 }]}
        onPress={fetchPlaces}>
        <Text style={styles.refreshButtonText}>↻</Text>
      </TouchableOpacity>
    </View>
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
    backgroundColor: '#f5f5f5',
    gap: 16,
  },
  loadingText: {
    fontSize: 16,
    color: '#007AFF',
    marginTop: 10,
  },
  errorText: {
    fontSize: 16,
    color: '#666',
    marginBottom: 16,
  },
  placeCard: {
    position: 'absolute',
    left: 16,
    right: 16,
    backgroundColor: '#fff',
    borderRadius: 8,
    padding: 12,
    elevation: 5,
  },
  placeName: {
    fontSize: 16,
    fontWeight: '600',
    color: '#000',
    marginBottom: 6,
  },
  placeDistance: {
    fontSize: 14,
    color: '#666',
    marginBottom: 10,
  },
  closeButton: {
    backgroundColor: '#007AFF',
    padding: 8,
    borderRadius: 4,
    alignItems: 'center',
  },
  closeButtonText: {
    color: '#fff',
    fontSize: 12,
    fontWeight: '600',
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

