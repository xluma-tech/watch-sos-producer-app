# Quick Start Guide - SOS Watch WebRTC Producer

## Prerequisites

- Android Studio (latest version)
- Android device/emulator with API 26+ (Android 8.0+)
- Running signaling server (from `stadium-streaming-demo`)
- Camera and microphone permissions

## Step 1: Start the Signaling Server

```bash
cd ../stadium-streaming-demo
npm install
npm start
```

Server should be running on `http://localhost:3000`

## Step 2: Configure Server URL

Edit `app/src/main/java/com/soswatch/app/services/SocketService.kt`:

### For Android Emulator:
```kotlin
private const val SERVER_URL = "http://10.0.2.2:3000"
```

### For Real Device:
```kotlin
// Replace with your computer's IP address
private const val SERVER_URL = "http://192.168.1.100:3000"
```

To find your IP:
- **Windows:** `ipconfig`
- **Mac/Linux:** `ifconfig` or `ip addr`

## Step 3: Build the App

### Using Android Studio:
1. Open `stadium-sos-new` folder in Android Studio
2. Wait for Gradle sync to complete
3. Click "Run" (green play button)
4. Select your device/emulator

### Using Command Line:
```bash
cd stadium-sos-new
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

## Step 4: Setup Trusted Contacts

1. Launch the app
2. Tap "Select Contact"
3. Add at least one emergency contact:
   - Pick from contacts, OR
   - Enter manually with country code

## Step 5: Start Streaming

1. Tap the red "SOS" button
2. Grant camera, microphone, and location permissions
3. Wait for "🔴 LIVE" status
4. Stream is now active!

## Step 6: View the Stream

### Option A: Web Viewer
1. Open browser: `http://localhost:3000`
2. Click on the active producer
3. Video should start playing

### Option B: Flutter Viewer App
1. Run the Flutter viewer from `streaming_app_demo`
2. Select the producer
3. Watch the stream

## Testing Checklist

- [ ] Socket connects successfully
- [ ] Camera preview shows on watch
- [ ] "🔴 LIVE" status appears
- [ ] Viewer count updates when viewers join
- [ ] Location updates are sent
- [ ] SMS is sent to trusted contacts
- [ ] Stream is visible on viewer side
- [ ] Audio is working
- [ ] Stop button ends the stream

## Troubleshooting

### "Connection failed"
- Check server is running
- Verify server URL is correct
- Check device has internet access
- Try pinging server from device

### "Camera failed"
- Grant camera permission
- Close other apps using camera
- Restart the app

### "No video on viewer"
- Check ICE candidates are exchanging
- Verify firewall allows WebRTC traffic
- Check logs for WebRTC errors
- Try different network

### Viewer count stays at 0
- Check viewer is connecting to same server
- Verify Socket.IO events are firing
- Check server logs for viewer connection

## Logs

### View Android Logs:
```bash
adb logcat | grep -E "SocketService|WebRTCService|SOSStreamActivity"
```

### Key Log Messages:
- `Socket connected: <socket-id>` - Socket.IO connected
- `Producer ready received` - Server acknowledged
- `New viewer received` - Viewer joined
- `ICE candidate generated` - WebRTC negotiation
- `Connection state: CONNECTED` - Stream established

## Network Requirements

### Ports:
- **3000** - Socket.IO signaling server
- **19302** - STUN server (Google)
- **80/443** - TURN servers (OpenRelay)

### Firewall:
- Allow outbound UDP for WebRTC
- Allow TCP connections to signaling server

## Performance Tips

1. **Battery:** Streaming is power-intensive, keep watch charged
2. **Network:** Use WiFi for best quality
3. **Resolution:** 1280x720 @ 30fps is default
4. **Viewers:** Each viewer creates a separate peer connection

## Next Steps

- Test with multiple viewers
- Try on different networks
- Test location accuracy
- Verify SMS delivery
- Check battery consumption
- Test in low-light conditions

## Support

Check these files for more details:
- `WEBRTC_SETUP.md` - Detailed setup guide
- `IMPLEMENTATION_COMPARISON.md` - Architecture details
- Server logs in `stadium-streaming-demo`
- Android logs via `adb logcat`
