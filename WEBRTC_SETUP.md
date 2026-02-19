# SOS Watch - WebRTC Producer Implementation

This Android watch app now implements WebRTC-based live streaming, similar to the Flutter producer app.

## Architecture

The app follows the same pattern as the Flutter/Web producer implementations:

1. **Socket.IO** for signaling (offer/answer/ICE candidates)
2. **WebRTC** for real-time video/audio streaming
3. **Location tracking** with GPS updates
4. **SMS alerts** to trusted contacts

## Key Components

### Services

- **SocketService** (`services/SocketService.kt`)
  - Manages Socket.IO connection to signaling server
  - Handles connection/disconnection events
  - Default server: `http://10.0.2.2:3000` (Android emulator)

- **WebRTCService** (`services/WebRTCService.kt`)
  - Initializes WebRTC PeerConnectionFactory
  - Creates local media streams (video + audio)
  - Manages peer connections for multiple viewers
  - Handles SDP offer/answer exchange
  - Processes ICE candidates

### Activities

- **MainActivity** - Contact management and SOS trigger
- **SOSStreamActivity** - Live streaming with WebRTC

## Setup Instructions

### 1. Update Server URL

Edit `SocketService.kt` and change the server URL:

```kotlin
// For Android Emulator
private const val SERVER_URL = "http://10.0.2.2:3000"

// For Real Device (replace with your server IP)
private const val SERVER_URL = "http://YOUR_SERVER_IP:3000"
```

### 2. Server Requirements

Your signaling server must handle these Socket.IO events:

**Producer Events (Emit):**
- `producer-join` - Join as producer with name
- `producer-streaming` - Confirm streaming started
- `producer-leave` - Leave streaming session
- `offer` - Send WebRTC offer to viewer
- `ice-candidate` - Send ICE candidate to viewer
- `location-update` - Send GPS coordinates

**Producer Events (Listen):**
- `producer-ready` - Server confirms producer joined
- `new-viewer` - New viewer wants to watch
- `viewer-disconnected` - Viewer left
- `answer` - Viewer's SDP answer
- `ice-candidate` - Viewer's ICE candidate

### 3. Dependencies

The following dependencies are added in `app/build.gradle.kts`:

```kotlin
// WebRTC
implementation("io.github.webrtc-sdk:android:125.6422.06")

// Socket.IO
implementation("io.socket:socket.io-client:2.1.0")

// JSON
implementation("com.google.code.gson:gson:2.10.1")
```

### 4. Build & Run

```bash
cd stadium-sos-new
./gradlew assembleDebug
```

Or use Android Studio to build and deploy to your watch/device.

## WebRTC Flow

### Producer Side (Watch App)

1. **Initialize**
   - Connect to Socket.IO server
   - Initialize WebRTC PeerConnectionFactory
   - Create local media stream (camera + microphone)

2. **Join Session**
   - Emit `producer-join` with producer name
   - Wait for `producer-ready` event
   - Emit `producer-streaming` to confirm

3. **Handle New Viewers**
   - Receive `new-viewer` event with viewerId
   - Create PeerConnection for that viewer
   - Add local video/audio tracks
   - Create SDP offer
   - Send offer via Socket.IO

4. **Complete Connection**
   - Receive SDP answer from viewer
   - Set remote description
   - Exchange ICE candidates
   - WebRTC connection established

5. **Stream**
   - Video/audio flows directly via WebRTC
   - Location updates via Socket.IO
   - Handle viewer disconnections

## Differences from Flutter Implementation

### Similarities
- Same Socket.IO event flow
- Same WebRTC signaling pattern
- Same ICE server configuration
- Same location tracking approach

### Differences
- Uses native Android WebRTC SDK instead of flutter_webrtc
- Uses SurfaceViewRenderer instead of RTCVideoView
- Uses Camera2 API via WebRTC capturer
- Direct Java/Kotlin WebRTC APIs

## Testing

### With Android Emulator
1. Start your signaling server
2. Use `http://10.0.2.2:3000` as server URL
3. Run the watch app in emulator
4. Open viewer app/web page to watch stream

### With Real Device
1. Connect device and server to same network
2. Update server URL to your computer's IP
3. Install APK on watch
4. Trigger SOS to start streaming

## Troubleshooting

### Connection Issues
- Check server URL is correct
- Verify server is running
- Check firewall settings
- Ensure device has internet access

### Camera Issues
- Grant camera permission
- Check camera is not used by another app
- Try switching between front/back camera

### No Video on Viewer
- Check ICE candidates are exchanging
- Verify STUN/TURN servers are accessible
- Check network allows UDP traffic
- Look for WebRTC errors in logs

### Performance
- Lower resolution if needed (currently 1280x720)
- Reduce frame rate (currently 30fps)
- Check CPU usage on watch
- Monitor battery consumption

## Server Configuration

Your signaling server should match the implementation in `stadium-streaming-demo/server.js`. Key requirements:

- Socket.IO server
- Room management for producers/viewers
- SDP offer/answer relay
- ICE candidate relay
- Location update handling

## Next Steps

- [ ] Add chat functionality (like Flutter app)
- [ ] Implement adaptive bitrate
- [ ] Add connection quality indicators
- [ ] Support multiple camera switching
- [ ] Add recording capability
- [ ] Implement viewer authentication

## Resources

- [WebRTC Android SDK](https://github.com/webrtc-sdk/android)
- [Socket.IO Client](https://socket.io/docs/v4/client-api/)
- [WebRTC Samples](https://webrtc.github.io/samples/)
