# SOS Watch - File Structure

## New Files Added for WebRTC

```
stadium-sos-new/
├── app/
│   ├── src/main/java/com/soswatch/app/
│   │   ├── services/                          [NEW]
│   │   │   ├── SocketService.kt              [NEW] - Socket.IO client
│   │   │   └── WebRTCService.kt              [NEW] - WebRTC peer connections
│   │   ├── MainActivity.kt                    [EXISTING] - Contact management
│   │   ├── SOSStreamActivity.kt              [UPDATED] - Now uses WebRTC
│   │   └── TrustedContacts.kt                [EXISTING] - Contact storage
│   └── build.gradle.kts                       [UPDATED] - Added dependencies
├── settings.gradle.kts                        [UPDATED] - Added JitPack repo
├── WEBRTC_SETUP.md                           [NEW] - Setup instructions
├── IMPLEMENTATION_COMPARISON.md              [NEW] - Flutter vs Android comparison
├── QUICK_START.md                            [NEW] - Quick start guide
└── FILE_STRUCTURE.md                         [NEW] - This file
```

## File Purposes

### Core Services

#### `services/SocketService.kt`
- Manages Socket.IO connection to signaling server
- Handles connection lifecycle (connect/disconnect)
- Configurable server URL
- Event listeners for connection status

**Key Methods:**
- `connect()` - Establish Socket.IO connection
- `disconnect()` - Close connection and cleanup
- `isConnected()` - Check connection status

#### `services/WebRTCService.kt`
- Initializes WebRTC PeerConnectionFactory
- Creates and manages local media streams
- Handles multiple peer connections (one per viewer)
- Manages SDP offer/answer exchange
- Processes ICE candidates

**Key Methods:**
- `initialize()` - Setup WebRTC factory
- `createLocalMediaStream()` - Get camera/mic access
- `createProducerConnection()` - Create peer for viewer
- `setRemoteAnswer()` - Handle viewer's answer
- `addIceCandidate()` - Add ICE candidate
- `removeViewerConnection()` - Cleanup viewer
- `dispose()` - Release all resources

### Activities

#### `SOSStreamActivity.kt` (Updated)
- Main streaming activity
- Integrates SocketService and WebRTCService
- Displays camera preview using SurfaceViewRenderer
- Shows streaming status and viewer count
- Handles location tracking
- Sends emergency SMS

**Key Changes:**
- Replaced CameraX PreviewView with WebRTC SurfaceViewRenderer
- Replaced MockSOSApi with real Socket.IO/WebRTC
- Added viewer count display
- Added WebRTC lifecycle management

### Configuration Files

#### `app/build.gradle.kts` (Updated)
Added dependencies:
```kotlin
// WebRTC
implementation("io.github.webrtc-sdk:android:125.6422.06")

// Socket.IO
implementation("io.socket:socket.io-client:2.1.0")

// JSON
implementation("com.google.code.gson:gson:2.10.1")
```

Added packaging options:
```kotlin
packagingOptions {
    resources {
        excludes += setOf("META-INF/INDEX.LIST", "META-INF/io.netty.versions.properties")
    }
}
```

#### `settings.gradle.kts` (Updated)
Added JitPack repository:
```kotlin
repositories {
    google()
    mavenCentral()
    maven("https://jitpack.io")  // For WebRTC SDK
}
```

### Layout Files

#### `res/layout/activity_sos_stream.xml` (Updated)
Changed from:
```xml
<androidx.camera.view.PreviewView
    android:id="@+id/cameraPreview" />
```

To:
```xml
<org.webrtc.SurfaceViewRenderer
    android:id="@+id/cameraPreview" />
```

Added viewer count:
```xml
<TextView
    android:id="@+id/viewerCountText"
    android:text="👁 0 viewers" />
```

## Documentation Files

### `WEBRTC_SETUP.md`
- Detailed setup instructions
- Server configuration guide
- WebRTC flow explanation
- Troubleshooting tips
- Architecture overview

### `IMPLEMENTATION_COMPARISON.md`
- Side-by-side comparison with Flutter app
- Event structure comparison
- Code pattern analysis
- Platform differences
- Similarity assessment

### `QUICK_START.md`
- Step-by-step getting started guide
- Configuration instructions
- Testing checklist
- Common issues and solutions
- Log viewing commands

### `FILE_STRUCTURE.md`
- This file
- Complete file listing
- Purpose of each file
- Key changes summary

## Dependencies Overview

### WebRTC SDK
- **Package:** `io.github.webrtc-sdk:android`
- **Version:** 125.6422.06
- **Purpose:** Real-time video/audio streaming
- **Source:** JitPack (maintained fork)

### Socket.IO Client
- **Package:** `io.socket:socket.io-client`
- **Version:** 2.1.0
- **Purpose:** Signaling (SDP/ICE exchange)
- **Protocol:** WebSocket-based

### Gson
- **Package:** `com.google.code.gson:gson`
- **Version:** 2.10.1
- **Purpose:** JSON serialization (optional, using org.json instead)

### Existing Dependencies
- AndroidX Core, Wear, AppCompat
- CameraX (still used for fallback)
- Coroutines
- Google Play Services Location

## Code Statistics

### Lines of Code (Approximate)

| File | Lines | Purpose |
|------|-------|---------|
| SocketService.kt | 60 | Socket.IO management |
| WebRTCService.kt | 350 | WebRTC peer connections |
| SOSStreamActivity.kt | 350 | Streaming UI & logic |
| MainActivity.kt | 400 | Contact management (existing) |
| TrustedContacts.kt | 50 | Contact storage (existing) |

**Total New Code:** ~760 lines
**Total Updated Code:** ~350 lines

## Build Artifacts

After building, you'll find:
```
app/build/outputs/apk/debug/
└── app-debug.apk          # Installable APK

app/build/outputs/apk/release/
└── app-release.apk        # Production APK (after signing)
```

## Runtime Permissions Required

1. **CAMERA** - Video streaming
2. **RECORD_AUDIO** - Audio streaming
3. **INTERNET** - Socket.IO and WebRTC
4. **ACCESS_FINE_LOCATION** - GPS tracking
5. **SEND_SMS** - Emergency alerts
6. **READ_CONTACTS** - Contact picker (optional)

## Network Communication

### Socket.IO Events (Port 3000)
- Signaling messages
- Location updates
- Session management

### WebRTC Connections
- **STUN:** UDP 19302 (Google)
- **TURN:** TCP/UDP 80, 443 (OpenRelay)
- **Media:** UDP (dynamic ports)

## Testing Files

No automated tests yet. Manual testing via:
- Android Studio Run
- ADB logcat
- Server logs
- Viewer apps

## Future Enhancements

Potential new files:
- `services/ChatService.kt` - Chat functionality
- `services/RecordingService.kt` - Stream recording
- `utils/BitrateAdapter.kt` - Adaptive quality
- `models/StreamStats.kt` - Connection metrics
- `ui/SettingsActivity.kt` - Configuration UI

## Related Projects

This implementation works with:
- **Server:** `stadium-streaming-demo/server.js`
- **Flutter Viewer:** `streaming_app_demo/lib/screens/viewer_screen.dart`
- **Web Viewer:** `stadium-streaming-demo/views/viewer.ejs`
- **Flutter Producer:** `streaming_app_demo/lib/screens/producer_screen.dart`

All share the same signaling protocol and can interoperate seamlessly.
