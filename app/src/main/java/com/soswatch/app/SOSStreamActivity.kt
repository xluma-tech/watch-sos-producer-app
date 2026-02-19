package com.soswatch.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.os.Looper
import android.util.Log
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.*
import com.soswatch.app.services.SocketService
import com.soswatch.app.services.WebRTCService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.webrtc.EglBase
import org.webrtc.RendererCommon
import org.webrtc.SurfaceViewRenderer

class SOSStreamActivity : ComponentActivity() {

    private lateinit var cameraPreview: SurfaceViewRenderer
    private lateinit var statusText: TextView
    private lateinit var sessionText: TextView
    private lateinit var locationText: TextView
    private lateinit var viewerCountText: TextView
    private lateinit var stopButton: Button

    private lateinit var socketService: SocketService
    private lateinit var webRTCService: WebRTCService
    private var localVideoTrack: org.webrtc.VideoTrack? = null
    
    private var isStreaming = false
    private var isCleaningUp = false
    private val connectedViewers = mutableSetOf<String>()
    
    // Location
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private var currentLocation: Location? = null

    companion object {
        private const val TAG = "SOSStreamActivity"
        private const val LOCATION_UPDATE_INTERVAL = 5000L // 5 seconds
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sos_stream)

        initViews()
        initServices()
        initLocation()
        startSOSSession()
    }

    private fun initViews() {
        cameraPreview = findViewById(R.id.cameraPreview)
        statusText = findViewById(R.id.statusText)
        sessionText = findViewById(R.id.sessionText)
        locationText = findViewById(R.id.locationText)
        viewerCountText = findViewById(R.id.viewerCountText)
        stopButton = findViewById(R.id.stopButton)

        stopButton.setOnClickListener {
            stopStreaming()
        }
    }

    private fun initServices() {
        socketService = SocketService()
        webRTCService = WebRTCService(this, socketService)
        
        try {
            webRTCService.initialize()
            
            // Initialize SurfaceViewRenderer with WebRTC's EglBase
            val eglBaseContext = webRTCService.getEglBaseContext()
            if (eglBaseContext != null) {
                cameraPreview.init(eglBaseContext, null)
                cameraPreview.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                cameraPreview.setMirror(true)
                cameraPreview.setEnableHardwareScaler(true)
                Log.d(TAG, "SurfaceViewRenderer initialized successfully")
            } else {
                Log.e(TAG, "Failed to get EglBase context")
                Toast.makeText(this, "WebRTC initialization failed", Toast.LENGTH_SHORT).show()
                finish()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing services", e)
            Toast.makeText(this, "Initialization error: ${e.message}", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun initLocation() {
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { location ->
                    currentLocation = location
                    updateLocationUI(location)
                    sendLocationToServer(location)
                }
            }
        }
    }

    private fun updateLocationUI(location: Location) {
        val lat = String.format("%.5f", location.latitude)
        val lng = String.format("%.5f", location.longitude)
        locationText.text = "📍 $lat, $lng"
    }

    private fun sendLocationToServer(location: Location) {
        socketService.socket?.emit("location-update", JSONObject().apply {
            put("lat", location.latitude)
            put("lng", location.longitude)
        })
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) 
            != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "Location permission not granted")
            return
        }

        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, LOCATION_UPDATE_INTERVAL)
            .setMinUpdateIntervalMillis(LOCATION_UPDATE_INTERVAL / 2)
            .build()

        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
        Log.d(TAG, "Location updates started")
    }

    private fun stopLocationUpdates() {
        fusedLocationClient.removeLocationUpdates(locationCallback)
        Log.d(TAG, "Location updates stopped")
    }

    private fun startSOSSession() {
        lifecycleScope.launch {
            statusText.text = "Connecting..."
            
            // Connect socket
            socketService.connect()
            
            // Wait for connection
            var attempts = 0
            while (!socketService.isConnected() && attempts < 10) {
                delay(500)
                attempts++
            }
            
            if (!socketService.isConnected()) {
                withContext(Dispatchers.Main) {
                    statusText.text = "Connection failed"
                    Toast.makeText(this@SOSStreamActivity, "Failed to connect to server", Toast.LENGTH_SHORT).show()
                    finish()
                }
                return@launch
            }
            
            setupSocketListeners()
            
            // Create local media stream
            val eglBaseContext = webRTCService.getEglBaseContext()
            if (eglBaseContext == null) {
                withContext(Dispatchers.Main) {
                    statusText.text = "Init failed"
                    Toast.makeText(this@SOSStreamActivity, "WebRTC initialization failed", Toast.LENGTH_SHORT).show()
                    finish()
                }
                return@launch
            }
            
            val surfaceTextureHelper = org.webrtc.SurfaceTextureHelper.create(
                "CaptureThread",
                eglBaseContext
            )
            
            val localStream = webRTCService.createLocalMediaStream(surfaceTextureHelper)
            
            if (localStream == null) {
                withContext(Dispatchers.Main) {
                    statusText.text = "Camera failed"
                    Toast.makeText(this@SOSStreamActivity, "Failed to access camera", Toast.LENGTH_SHORT).show()
                    finish()
                }
                return@launch
            }
            
            // Attach video track to preview
            val videoTrack = localStream.videoTracks.firstOrNull()
            if (videoTrack != null) {
                localVideoTrack = videoTrack
                videoTrack.addSink(cameraPreview)
                Log.d(TAG, "Video track attached to renderer")
            }
            
            // Emit producer-join
            val producerName = "SOS Watch ${android.os.Build.MODEL}"
            socketService.socket?.emit("producer-join", JSONObject().apply {
                put("producerName", producerName)
            })
            
            Log.d(TAG, "Producer join emitted")
        }
    }

    private fun setupSocketListeners() {
        socketService.socket?.on("producer-ready") { args ->
            Log.d(TAG, "Producer ready received")
            runOnUiThread {
                val data = args.getOrNull(0) as? JSONObject
                val sessionId = data?.optString("sessionId") ?: "Unknown"
                sessionText.text = "Session: $sessionId"
                statusText.text = "🔴 LIVE"
                isStreaming = true
                
                // Emit producer-streaming
                socketService.socket?.emit("producer-streaming")
                
                // Start location updates
                startLocationUpdates()
            }
        }
        
        socketService.socket?.on("new-viewer") { args ->
            Log.d(TAG, "New viewer received")
            val data = args.getOrNull(0) as? JSONObject
            val viewerId = data?.optString("viewerId")
            
            if (viewerId != null) {
                runOnUiThread {
                    connectedViewers.add(viewerId)
                    updateViewerCount()
                }
                
                // Create peer connection for this viewer
                webRTCService.createProducerConnection(viewerId) { iceCandidate ->
                    socketService.socket?.emit("ice-candidate", JSONObject().apply {
                        put("candidate", JSONObject().apply {
                            put("candidate", iceCandidate.sdp)
                            put("sdpMid", iceCandidate.sdpMid)
                            put("sdpMLineIndex", iceCandidate.sdpMLineIndex)
                        })
                        put("targetId", viewerId)
                    })
                }
            }
        }
        
        socketService.socket?.on("viewer-disconnected") { args ->
            Log.d(TAG, "Viewer disconnected")
            val data = args.getOrNull(0) as? JSONObject
            val viewerId = data?.optString("viewerId")
            
            if (viewerId != null) {
                webRTCService.removeViewerConnection(viewerId)
                runOnUiThread {
                    connectedViewers.remove(viewerId)
                    updateViewerCount()
                }
            }
        }
        
        socketService.socket?.on("answer") { args ->
            Log.d(TAG, "Answer received")
            val data = args.getOrNull(0) as? JSONObject
            val viewerId = data?.optString("viewerId")
            val answer = data?.optJSONObject("answer")
            
            if (viewerId != null && answer != null) {
                webRTCService.setRemoteAnswer(viewerId, answer)
            }
        }
        
        socketService.socket?.on("ice-candidate") { args ->
            Log.d(TAG, "ICE candidate received")
            val data = args.getOrNull(0) as? JSONObject
            val senderId = data?.optString("senderId")
            val candidate = data?.optJSONObject("candidate")
            
            if (senderId != null && candidate != null) {
                webRTCService.addIceCandidate(senderId, candidate)
            }
        }
    }

    private fun updateViewerCount() {
        viewerCountText.text = "👁 ${connectedViewers.size} viewers"
    }

    private fun stopStreaming() {
        isStreaming = false
        
        lifecycleScope.launch {
            // Emit producer-leave
            socketService.socket?.emit("producer-leave")
            
            withContext(Dispatchers.Main) {
                cleanup()
                finish()
            }
        }
    }

    private fun cleanup() {
        if (isCleaningUp) {
            Log.d(TAG, "Cleanup already in progress, skipping")
            return
        }
        isCleaningUp = true
        
        Log.d(TAG, "Starting cleanup...")
        
        // CRITICAL: Remove video track from renderer FIRST
        try {
            if (localVideoTrack != null) {
                localVideoTrack?.removeSink(cameraPreview)
                Log.d(TAG, "Video track removed from renderer")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error removing video track sink", e)
        }
        
        // Now safe to release renderer
        try {
            cameraPreview.release()
            Log.d(TAG, "Camera preview released")
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing camera preview", e)
        }
        
        // Stop location updates
        stopLocationUpdates()
        
        // Dispose WebRTC service (this will stop capture and dispose everything)
        try {
            webRTCService.dispose()
            Log.d(TAG, "WebRTC service disposed")
        } catch (e: Exception) {
            Log.e(TAG, "Error disposing WebRTC service", e)
        }
        
        // Disconnect socket
        try {
            socketService.disconnect()
            Log.d(TAG, "Socket disconnected")
        } catch (e: Exception) {
            Log.e(TAG, "Error disconnecting socket", e)
        }
        
        Log.d(TAG, "Cleanup completed")
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isStreaming && !isCleaningUp) {
            isStreaming = false
            cleanup()
        }
    }
}
