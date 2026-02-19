# SOS Watch - WebRTC Live Streaming Producer

An Android watch application that streams live video/audio via WebRTC for emergency situations, with GPS tracking and SMS alerts to trusted contacts.

## 🚨 Overview

SOS Watch transforms your Android watch into an emergency live streaming device. When activated, it:
- 📹 Streams live video and audio via WebRTC
- 📍 Tracks and broadcasts your GPS location
- 📱 Sends SMS alerts with location to trusted contacts
- 👥 Supports multiple simultaneous viewers
- 🔴 Shows real-time streaming status

## ✨ Features

- **Real-time Streaming:** WebRTC-based video/audio streaming
- **Multi-viewer Support:** Multiple people can watch simultaneously
- **GPS Tracking:** Continuous location updates every 5 seconds
- **Emergency SMS:** Automatic SMS with Google Maps link to contacts
- **Contact Management:** Store up to 5 trusted emergency contacts
- **Live Status:** Shows viewer count and streaming status
- **Low Latency:** Direct peer-to-peer connections when possible
- **Cross-platform:** Works with web and mobile viewers

## 📋 Requirements

- Android 8.0+ (API 26+)
- Camera and microphone
- Internet connection (WiFi or cellular)
- GPS capability
- SMS capability (for alerts)

## 🚀 Quick Start

### 1. Setup Server

```bash
cd ../stadium-streaming-demo
npm install
npm start
```

### 2. Configure App

Edit `app/src/main/java/com/soswatch/app/services/SocketService.kt`:

```kotlin
// For emulator
private const val SERVER_URL = "http://10.0.2.2:3000"

// For real device (use your computer's IP)
private const val SERVER_URL = "http://192.168.1.100:3000"
```

### 3. Build & Install

```bash
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

### 4. Use the App

1. Launch app
2. Add trusted contacts
3. Tap SOS button
4. Grant permissions
5. Start streaming!

## 📖 Documentation

- **[Quick Start Guide](QUICK_START.md)** - Get up and running fast
- **[Setup Guide](WEBRTC_SETUP.md)** - Detailed configuration
- **[Implementation Comparison](IMPLEMENTATION_COMPARISON.md)** - Flutter vs Android
- **[File Structure](FILE_STRUCTURE.md)** - Code organization
- **[Deployment Checklist](DEPLOYMENT_CHECKLIST.md)** - Production deployment
- **[Summary](SUMMARY.md)** - Complete overview

## 🏗️ Architecture

```
┌─────────────────────────────────────┐
│         SOS Watch App               │
├─────────────────────────────────────┤
│  MainActivity (Contact Management)  │
│  SOSStreamActivity (Streaming)      │
├─────────────────────────────────────┤
│  SocketService    │  WebRTCService  │
│  (Signaling)      │  (Media Stream) │
└─────────┬─────────┴─────────┬───────┘
          │                   │
          ▼                   ▼
    Socket.IO Server    STUN/TURN Servers
          │                   │
          └─────────┬─────────┘
                    │
              ┌─────▼─────┐
              │  Viewers  │
              └───────────┘
```

## 🔧 Technology Stack

- **Language:** Kotlin
- **WebRTC:** io.github.webrtc-sdk:android
- **Signaling:** Socket.IO Client
- **Camera:** WebRTC Camera2 Capturer
- **Location:** Google Play Services Location
- **UI:** Android XML Layouts

## 📱 Screenshots

```
┌─────────────────────┐     ┌─────────────────────┐
│   Main Screen       │     │  Streaming Screen   │
│                     │     │                     │
│  [Select Contact]   │     │  🔴 LIVE            │
│                     │     │  Session: abc123    │
│  Contacts: 3/5      │     │  👁 2 viewers       │
│  ✓ John Doe         │     │  📍 37.7749,-122.41 │
│  ✓ Jane Smith       │     │                     │
│  ✓ Emergency        │     │  [Camera Preview]   │
│                     │     │                     │
│  [🚨 SOS Button]    │     │  [Stop Streaming]   │
└─────────────────────┘     └─────────────────────┘
```

## 🔌 API / Events

### Socket.IO Events (Emitted)

| Event | Data | Purpose |
|-------|------|---------|
| `producer-join` | `{producerName}` | Join as producer |
| `producer-streaming` | - | Confirm streaming |
| `producer-leave` | - | Leave session |
| `offer` | `{offer, viewerId}` | WebRTC offer |
| `ice-candidate` | `{candidate, targetId}` | ICE candidate |
| `location-update` | `{lat, lng}` | GPS location |

### Socket.IO Events (Received)

| Event | Handler | Purpose |
|-------|---------|---------|
| `producer-ready` | Start streaming | Server ready |
| `new-viewer` | Create peer connection | Viewer joined |
| `viewer-disconnected` | Remove peer | Viewer left |
| `answer` | Set remote description | WebRTC answer |
| `ice-candidate` | Add ICE candidate | ICE candidate |

## 🧪 Testing

### Manual Testing

```bash
# View logs
adb logcat | grep -E "SocketService|WebRTCService|SOSStreamActivity"

# Install debug build
./gradlew installDebug

# Run tests (when available)
./gradlew test
```

### Test Checklist

- [ ] Socket connects successfully
- [ ] Camera preview displays
- [ ] Audio is captured
- [ ] Location updates work
- [ ] SMS is sent to contacts
- [ ] Viewer can connect
- [ ] Multiple viewers work
- [ ] Stop button works
- [ ] Cleanup on exit

## 🐛 Troubleshooting

### Connection Failed
- Check server is running
- Verify server URL is correct
- Check device internet connection
- Review firewall settings

### Camera Not Working
- Grant camera permission
- Close other camera apps
- Restart the app
- Check camera hardware

### No Video on Viewer
- Check ICE candidates exchanging
- Verify STUN/TURN servers accessible
- Check network allows UDP
- Review WebRTC logs

### Location Not Updating
- Grant location permission
- Enable GPS on device
- Check location services
- Verify outdoor/clear sky

## 🔐 Security Considerations

- **Permissions:** Requests only necessary permissions
- **Data:** Location shared only during active stream
- **Contacts:** Stored locally on device
- **Network:** Use HTTPS/WSS in production
- **Authentication:** Consider adding viewer authentication

## 🚀 Performance

- **Resolution:** 1280x720 @ 30fps
- **Bitrate:** ~1-2 Mbps per viewer
- **CPU:** Moderate usage (video encoding)
- **Battery:** High consumption during streaming
- **Network:** Requires stable connection

## 🔄 Compatibility

### Works With
- ✅ Flutter viewer app
- ✅ Web viewer (Chrome, Firefox, Safari)
- ✅ Mobile viewer apps
- ✅ Any WebRTC-compatible client

### Tested On
- Android 8.0 - 14
- Various watch models
- Emulator
- Real devices

## 📦 Dependencies

```kotlin
// WebRTC
implementation("io.github.webrtc-sdk:android:125.6422.06")

// Socket.IO
implementation("io.socket:socket.io-client:2.1.0")

// Location
implementation("com.google.android.gms:play-services-location:21.0.1")

// CameraX (fallback)
implementation("androidx.camera:camera-core:1.3.1")
```

## 🤝 Contributing

Contributions welcome! Please:
1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Add tests if applicable
5. Submit a pull request

## 📄 License

[Add your license here]

## 👥 Authors

[Add your name/team here]

## 🙏 Acknowledgments

- WebRTC SDK maintainers
- Socket.IO team
- OpenRelay for free TURN servers
- Flutter producer app (reference implementation)

## 📞 Support

- **Issues:** [GitHub Issues]
- **Email:** [Your email]
- **Docs:** See documentation files in this repo

## 🗺️ Roadmap

### Current Version (1.0)
- ✅ WebRTC streaming
- ✅ Multi-viewer support
- ✅ GPS tracking
- ✅ SMS alerts
- ✅ Contact management

### Future Versions
- [ ] Chat functionality
- [ ] Adaptive bitrate
- [ ] Connection quality indicators
- [ ] Stream recording
- [ ] Multiple camera support
- [ ] Viewer authentication
- [ ] End-to-end encryption
- [ ] Battery optimization mode

## ⚠️ Disclaimer

This app is designed for emergency situations. Always:
- Test thoroughly before relying on it
- Have backup emergency plans
- Know local emergency numbers
- Ensure device is charged
- Verify network coverage

**This is not a replacement for professional emergency services.**

## 📚 Related Projects

- **Server:** `stadium-streaming-demo` - Signaling server
- **Flutter App:** `streaming_app_demo` - Cross-platform implementation
- **Web Viewer:** Browser-based viewer interface

---

**Made with ❤️ for emergency response and safety**
