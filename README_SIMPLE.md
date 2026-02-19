# SOS Watch - Simple WebRTC Streaming

A simplified Android watch app that streams live video/audio via WebRTC with just one button - no contact management, no SMS, just pure streaming like the Flutter producer app.

## 🎯 What It Does

1. Tap the **SOS** button
2. Grant camera, microphone, and location permissions
3. Start streaming immediately
4. Video, audio, and GPS location are broadcast to viewers
5. Tap **Stop** to end the stream

That's it! Simple and focused.

## 🚀 Quick Setup

### 1. Start Server
```bash
cd ../stadium-streaming-demo
npm install
npm start
```

### 2. Configure Server URL

Edit `app/src/main/java/com/soswatch/app/services/SocketService.kt`:

```kotlin
// For emulator
private const val SERVER_URL = "http://10.0.2.2:3000"

// For real device
private const val SERVER_URL = "http://YOUR_IP:3000"
```

### 3. Build & Install

```bash
chmod +x gradlew
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

### 4. Use It

1. Launch app
2. Tap SOS button
3. Grant permissions
4. Start streaming!

## 📱 Features

✅ One-tap streaming  
✅ WebRTC video/audio  
✅ GPS location tracking  
✅ Multi-viewer support  
✅ Live viewer count  
✅ Connection status  

❌ No contact management  
❌ No SMS alerts  
❌ No complicated setup  

## 🎨 UI

```
┌─────────────────────┐
│    SOS Watch        │
│                     │
│                     │
│    ┌─────────┐     │
│    │         │     │
│    │   SOS   │     │
│    │         │     │
│    └─────────┘     │
│                     │
│  Tap to stream      │
└─────────────────────┘
```

## 🔧 Permissions Required

- **Camera** - Video streaming
- **Microphone** - Audio streaming  
- **Location** - GPS tracking

That's all! No SMS, no contacts.

## 📡 How It Works

```
Watch App → Socket.IO Server → Viewers
    ↓
WebRTC P2P Connection
    ↓
Direct video/audio stream
```

## 🧪 Testing

1. Start server
2. Run watch app
3. Tap SOS
4. Open viewer (web/Flutter)
5. Watch the stream!

## 🔍 Logs

```bash
adb logcat | grep -E "SocketService|WebRTCService|SOSStreamActivity"
```

## 📝 Files Changed

- `MainActivity.kt` - Simplified to just SOS button
- `SOSStreamActivity.kt` - Removed SMS/contact code
- `activity_main.xml` - Simple layout with one button
- `AndroidManifest.xml` - Removed SMS/contacts permissions

## 🎯 Comparison with Flutter Producer

| Feature | Flutter | Android Watch |
|---------|---------|---------------|
| One-tap streaming | ✅ | ✅ |
| WebRTC | ✅ | ✅ |
| Socket.IO | ✅ | ✅ |
| Location tracking | ✅ | ✅ |
| Multi-viewer | ✅ | ✅ |
| Chat | ✅ | ❌ (can add) |
| Contact management | ❌ | ❌ |
| SMS alerts | ❌ | ❌ |

**Result:** Nearly identical! Both are simple streaming producers.

## 🚀 Next Steps

Want to add features?
- [ ] Chat (like Flutter app)
- [ ] Name input dialog
- [ ] Stream quality settings
- [ ] Recording

But for now, it's beautifully simple!

---

**Made simple. Made focused. Made for streaming.**
