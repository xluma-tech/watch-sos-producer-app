# Implementation Comparison: Flutter vs Android Watch

## Overview

This document compares the WebRTC producer implementation between the Flutter app (`streaming_app_demo`) and the Android Watch app (`stadium-sos-new`).

## Architecture Comparison

### Flutter Producer (`producer_screen.dart`)

```dart
class _ProducerScreenState {
  late final SocketService _socketService;
  late final WebRTCService _webrtcService;
  final RTCVideoRenderer _localRenderer;
  
  // Flow:
  // 1. Initialize services
  // 2. Connect socket
  // 3. Setup listeners
  // 4. Get user media
  // 5. Emit producer-join
  // 6. Wait for producer-ready
  // 7. Emit producer-streaming
  // 8. Handle new viewers
}
```

### Android Watch (`SOSStreamActivity.kt`)

```kotlin
class SOSStreamActivity {
  private lateinit var socketService: SocketService
  private lateinit var webRTCService: WebRTCService
  private lateinit var cameraPreview: SurfaceViewRenderer
  
  // Flow:
  // 1. Initialize services
  // 2. Connect socket
  // 3. Setup listeners
  // 4. Create local media stream
  // 5. Emit producer-join
  // 6. Wait for producer-ready
  // 7. Emit producer-streaming
  // 8. Handle new viewers
}
```

**Similarity:** Identical flow and architecture pattern

## Socket.IO Events

### Events Emitted (Both Platforms)

| Event | Data | Purpose |
|-------|------|---------|
| `producer-join` | `{ producerName }` | Join as producer |
| `producer-streaming` | - | Confirm streaming |
| `producer-leave` | - | Leave session |
| `offer` | `{ offer, viewerId }` | Send SDP offer |
| `ice-candidate` | `{ candidate, targetId }` | Send ICE candidate |
| `location-update` | `{ lat, lng }` | Send GPS location |

### Events Listened (Both Platforms)

| Event | Handler | Purpose |
|-------|---------|---------|
| `producer-ready` | Set streaming state | Server confirms join |
| `new-viewer` | Create peer connection | New viewer joined |
| `viewer-disconnected` | Remove peer connection | Viewer left |
| `answer` | Set remote description | Viewer's SDP answer |
| `ice-candidate` | Add ICE candidate | Viewer's ICE candidate |

**Similarity:** 100% identical event structure

## WebRTC Implementation

### Flutter (`webrtc_service.dart`)

```dart
// Get user media
final stream = await navigator.mediaDevices.getUserMedia({
  'audio': { 'echoCancellation': true },
  'video': { 'width': 1280, 'height': 720 }
});

// Create peer connection
final pc = await createPeerConnection(configuration);

// Add tracks
for (var track in localStream!.getTracks()) {
  await pc.addTrack(track, localStream!);
}

// Create offer
RTCSessionDescription offer = await pc.createOffer();
await pc.setLocalDescription(offer);
```

### Android Watch (`WebRTCService.kt`)

```kotlin
// Create video source
localVideoSource = factory.createVideoSource(false)

// Create video capturer
videoCapturer = enumerator.createCapturer(cameraName, null)
videoCapturer.startCapture(1280, 720, 30)

// Create tracks
localVideoTrack = factory.createVideoTrack(VIDEO_TRACK_ID, localVideoSource)
localAudioTrack = factory.createAudioTrack(AUDIO_TRACK_ID, localAudioSource)

// Create peer connection
val peerConnection = factory.createPeerConnection(rtcConfig, observer)

// Add tracks
peerConnection.addTrack(localVideoTrack, listOf(LOCAL_STREAM_ID))
peerConnection.addTrack(localAudioTrack, listOf(LOCAL_STREAM_ID))

// Create offer
peerConnection.createOffer(sdpObserver, constraints)
```

**Difference:** API syntax differs, but logic is identical

## Media Constraints

### Flutter
```dart
'video': {
  'facingMode': 'user',
  'width': {'ideal': 1280},
  'height': {'ideal': 720}
}
```

### Android Watch
```kotlin
videoCapturer.startCapture(1280, 720, 30)
```

**Similarity:** Same resolution target (1280x720)

## ICE Servers

### Both Platforms Use Identical Configuration

```
STUN: stun:stun.l.google.com:19302
TURN: turn:openrelay.metered.ca:80
TURN: turn:openrelay.metered.ca:443
```

## Location Tracking

### Flutter
```dart
Geolocator.getPositionStream(
  locationSettings: LocationSettings(
    accuracy: LocationAccuracy.high,
    distanceFilter: 10,
  )
).listen((position) {
  socket.emit('location-update', {
    'lat': position.latitude,
    'lng': position.longitude,
  });
});
```

### Android Watch
```kotlin
val locationRequest = LocationRequest.Builder(
  Priority.PRIORITY_HIGH_ACCURACY, 
  5000L
).build()

fusedLocationClient.requestLocationUpdates(
  locationRequest, 
  locationCallback, 
  Looper.getMainLooper()
)

// In callback:
socket.emit("location-update", JSONObject().apply {
  put("lat", location.latitude)
  put("lng", location.longitude)
})
```

**Similarity:** Same approach, different APIs

## UI Components

### Flutter
- `RTCVideoView` for video preview
- `Scaffold` with overlays
- Material Design widgets

### Android Watch
- `SurfaceViewRenderer` for video preview
- `FrameLayout` with overlays
- Android XML layouts

**Difference:** Platform-specific UI, but same visual structure

## Lifecycle Management

### Flutter
```dart
@override
void dispose() {
  _locationSubscription?.cancel();
  _webrtcService.localStream?.getTracks().forEach((track) => track.stop());
  _socketService.socket?.emit('producer-leave');
  _localRenderer.dispose();
  _webrtcService.dispose();
  super.dispose();
}
```

### Android Watch
```kotlin
override fun onDestroy() {
  super.onDestroy()
  if (isStreaming) {
    stopLocationUpdates()
    webRTCService.dispose()
    cameraPreview.release()
    eglBase.release()
    socketService.disconnect()
  }
}
```

**Similarity:** Same cleanup pattern

## Key Differences

| Aspect | Flutter | Android Watch |
|--------|---------|---------------|
| Language | Dart | Kotlin |
| WebRTC SDK | flutter_webrtc | webrtc-sdk/android |
| Video View | RTCVideoView | SurfaceViewRenderer |
| Camera API | MediaDevices | Camera2Enumerator |
| Location | Geolocator | FusedLocationClient |
| UI Framework | Flutter Widgets | Android XML |
| Build System | Flutter | Gradle |

## Key Similarities

1. **Signaling Flow:** Identical Socket.IO event sequence
2. **WebRTC Pattern:** Same offer/answer/ICE exchange
3. **Media Configuration:** Same resolution and quality targets
4. **ICE Servers:** Identical STUN/TURN configuration
5. **Location Updates:** Same GPS tracking approach
6. **Viewer Management:** Same multi-viewer peer connection handling
7. **Cleanup:** Same resource disposal pattern

## Code Reusability

The signaling server can handle both implementations without modification because:
- Same Socket.IO event names
- Same data structures
- Same WebRTC SDP format
- Same ICE candidate format

## Performance Considerations

### Flutter
- Cross-platform overhead
- Dart VM
- Flutter rendering engine

### Android Watch
- Native performance
- Direct hardware access
- Optimized for wearables

## Conclusion

The Android Watch implementation successfully replicates the Flutter producer architecture with:
- **100% compatible signaling protocol**
- **Identical WebRTC flow**
- **Same feature set** (streaming, location, multi-viewer)
- **Platform-optimized implementation**

Both can connect to the same signaling server and stream to the same viewers without any server-side changes.
