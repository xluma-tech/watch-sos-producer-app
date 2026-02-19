package com.soswatch.app.services

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import org.json.JSONObject
import org.webrtc.*
import java.util.concurrent.ConcurrentHashMap

class WebRTCService(
    private val context: Context,
    private val socketService: SocketService
) {
    private var peerConnectionFactory: PeerConnectionFactory? = null
    private val peerConnections = ConcurrentHashMap<String, PeerConnection>()
    private var localVideoTrack: VideoTrack? = null
    private var localAudioTrack: AudioTrack? = null
    private var videoCapturer: CameraVideoCapturer? = null
    private var localVideoSource: VideoSource? = null
    private var localAudioSource: AudioSource? = null
    private var eglBase: EglBase? = null
    private var surfaceTextureHelper: SurfaceTextureHelper? = null
    private var isInitialized = false
    private var isDisposed = false
    
    private val mainHandler = Handler(Looper.getMainLooper())
    
    companion object {
        private const val TAG = "WebRTCService"
        private const val VIDEO_TRACK_ID = "video_track"
        private const val AUDIO_TRACK_ID = "audio_track"
        private const val LOCAL_STREAM_ID = "local_stream"
    }
    
    private val iceServers = listOf(
        PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("turn:openrelay.metered.ca:80")
            .setUsername("openrelayproject")
            .setPassword("openrelayproject")
            .createIceServer(),
        PeerConnection.IceServer.builder("turn:openrelay.metered.ca:443")
            .setUsername("openrelayproject")
            .setPassword("openrelayproject")
            .createIceServer()
    )
    
    fun initialize() {
        try {
            // Create single EglBase instance
            eglBase = EglBase.create()
            
            val options = PeerConnectionFactory.InitializationOptions.builder(context)
                .setEnableInternalTracer(false)
                .setFieldTrials("")
                .createInitializationOptions()
            PeerConnectionFactory.initialize(options)
            
            val encoderFactory = DefaultVideoEncoderFactory(
                eglBase?.eglBaseContext,
                true,
                true
            )
            val decoderFactory = DefaultVideoDecoderFactory(eglBase?.eglBaseContext)
            
            peerConnectionFactory = PeerConnectionFactory.builder()
                .setVideoEncoderFactory(encoderFactory)
                .setVideoDecoderFactory(decoderFactory)
                .setOptions(PeerConnectionFactory.Options())
                .createPeerConnectionFactory()
            
            isInitialized = true
            Log.d(TAG, "WebRTC initialized successfully")
        } catch (e: Exception) {
            isInitialized = false
            Log.e(TAG, "Error initializing WebRTC", e)
        }
    }
    
    fun getEglBaseContext(): EglBase.Context? = eglBase?.eglBaseContext
    
    fun createLocalMediaStream(helper: SurfaceTextureHelper): MediaStream? {
        try {
            if (!isInitialized) {
                Log.e(TAG, "WebRTC not initialized")
                return null
            }
            
            surfaceTextureHelper = helper
            
            val factory = peerConnectionFactory ?: run {
                Log.e(TAG, "PeerConnectionFactory not initialized")
                return null
            }
            
            // Create video source
            localVideoSource = factory.createVideoSource(false)
            
            // Create video capturer
            val enumerator = Camera2Enumerator(context)
            val deviceNames = enumerator.deviceNames
            
            // Try to find back camera first, then front camera
            var cameraName: String? = null
            for (name in deviceNames) {
                if (enumerator.isBackFacing(name)) {
                    cameraName = name
                    break
                }
            }
            if (cameraName == null && deviceNames.isNotEmpty()) {
                cameraName = deviceNames[0]
            }
            
            if (cameraName == null) {
                Log.e(TAG, "No camera found")
                return null
            }
            
            val capturer = enumerator.createCapturer(cameraName, null)
                ?: throw IllegalStateException("Failed to create camera capturer")
            
            videoCapturer = capturer as CameraVideoCapturer
            
            // Initialize capturer
            val videoCapturerLocal = videoCapturer ?: return null
            videoCapturerLocal.initialize(
                surfaceTextureHelper,
                context,
                localVideoSource?.capturerObserver
            )
            
            // Start capture at 1280x720, 30fps
            videoCapturerLocal.startCapture(1280, 720, 30)
            
            // Create video track
            localVideoTrack = factory.createVideoTrack(VIDEO_TRACK_ID, localVideoSource)
            localVideoTrack?.setEnabled(true)
            
            // Create audio source and track
            val audioConstraints = MediaConstraints().apply {
                mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
            }
            
            localAudioSource = factory.createAudioSource(audioConstraints)
            localAudioTrack = factory.createAudioTrack(AUDIO_TRACK_ID, localAudioSource)
            localAudioTrack?.setEnabled(true)
            
            // Create media stream
            val localStream = factory.createLocalMediaStream(LOCAL_STREAM_ID)
            localStream.addTrack(localVideoTrack)
            localStream.addTrack(localAudioTrack)
            
            Log.d(TAG, "Local media stream created with video and audio")
            return localStream
            
        } catch (e: Exception) {
            Log.e(TAG, "Error creating local media stream", e)
            return null
        }
    }
    
    fun createProducerConnection(
        viewerId: String,
        onIceCandidate: (IceCandidate) -> Unit
    ) {
        if (isDisposed) {
            Log.w(TAG, "WebRTC service disposed, cannot create connection")
            return
        }
        
        try {
            Log.d(TAG, "Creating peer connection for viewer: $viewerId")
            
            // Safety check: ensure tracks are ready
            if (localVideoTrack == null || localAudioTrack == null) {
                Log.e(TAG, "Cannot create peer connection: local tracks not ready")
                return
            }
            
            val rtcConfig = PeerConnection.RTCConfiguration(iceServers).apply {
                sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
                continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
            }
            
            val observer = object : PeerConnection.Observer {
                override fun onIceCandidate(candidate: IceCandidate?) {
                    candidate?.let {
                        Log.d(TAG, "ICE candidate generated for viewer: $viewerId")
                        onIceCandidate(it)
                    }
                }
                
                override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {
                    Log.d(TAG, "ICE candidates removed for viewer: $viewerId")
                }
                
                override fun onSignalingChange(state: PeerConnection.SignalingState?) {
                    Log.d(TAG, "Signaling state for viewer $viewerId: $state")
                }
                
                override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
                    Log.d(TAG, "ICE connection state for viewer $viewerId: $state")
                    if (state == PeerConnection.IceConnectionState.FAILED ||
                        state == PeerConnection.IceConnectionState.DISCONNECTED ||
                        state == PeerConnection.IceConnectionState.CLOSED) {
                        // CRITICAL: Post to main thread, never close inside callback
                        mainHandler.post {
                            removeViewerConnection(viewerId)
                        }
                    }
                }
                
                override fun onIceConnectionReceivingChange(receiving: Boolean) {
                    Log.d(TAG, "ICE connection receiving change for viewer $viewerId: $receiving")
                }
                
                override fun onIceGatheringChange(state: PeerConnection.IceGatheringState?) {
                    Log.d(TAG, "ICE gathering state for viewer $viewerId: $state")
                }
                
                override fun onConnectionChange(state: PeerConnection.PeerConnectionState?) {
                    Log.d(TAG, "Connection state for viewer $viewerId: $state")
                }
                
                override fun onAddStream(stream: MediaStream?) {
                    Log.d(TAG, "Stream added for viewer: $viewerId")
                }
                
                override fun onRemoveStream(stream: MediaStream?) {
                    Log.d(TAG, "Stream removed for viewer: $viewerId")
                }
                
                override fun onDataChannel(channel: DataChannel?) {
                    Log.d(TAG, "Data channel for viewer: $viewerId")
                }
                
                override fun onRenegotiationNeeded() {
                    Log.d(TAG, "Renegotiation needed for viewer: $viewerId")
                }
                
                override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {
                    Log.d(TAG, "Track added for viewer: $viewerId")
                }
            }
            
            val peerConnection = peerConnectionFactory?.createPeerConnection(rtcConfig, observer)
            
            if (peerConnection == null) {
                Log.e(TAG, "Failed to create peer connection")
                return
            }
            
            // Add tracks
            localVideoTrack?.let { peerConnection.addTrack(it, listOf(LOCAL_STREAM_ID)) }
            localAudioTrack?.let { peerConnection.addTrack(it, listOf(LOCAL_STREAM_ID)) }
            
            peerConnections[viewerId] = peerConnection
            
            // Create offer
            val constraints = MediaConstraints().apply {
                mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "false"))
                mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "false"))
            }
            
            peerConnection.createOffer(object : SdpObserver {
                override fun onCreateSuccess(sdp: SessionDescription?) {
                    sdp?.let {
                        Log.d(TAG, "Offer created for viewer: $viewerId")
                        peerConnection.setLocalDescription(object : SdpObserver {
                            override fun onSetSuccess() {
                                Log.d(TAG, "Local description set for viewer: $viewerId")
                                // Send offer via socket
                                val offerData = JSONObject().apply {
                                    put("offer", JSONObject().apply {
                                        put("type", it.type.canonicalForm())
                                        put("sdp", it.description)
                                    })
                                    put("viewerId", viewerId)
                                }
                                socketService.socket?.emit("offer", offerData)
                            }
                            
                            override fun onSetFailure(error: String?) {
                                Log.e(TAG, "Failed to set local description: $error")
                            }
                            
                            override fun onCreateSuccess(p0: SessionDescription?) {}
                            override fun onCreateFailure(p0: String?) {}
                        }, it)
                    }
                }
                
                override fun onSetSuccess() {}
                override fun onCreateFailure(error: String?) {
                    Log.e(TAG, "Failed to create offer: $error")
                }
                override fun onSetFailure(error: String?) {}
            }, constraints)
            
        } catch (e: Exception) {
            Log.e(TAG, "Error creating producer connection", e)
        }
    }
    
    fun setRemoteAnswer(viewerId: String, answer: JSONObject) {
        val peerConnection = peerConnections[viewerId]
        if (peerConnection == null) {
            Log.e(TAG, "Peer connection not found for viewer: $viewerId")
            return
        }
        
        val sdp = SessionDescription(
            SessionDescription.Type.ANSWER,
            answer.getString("sdp")
        )
        
        peerConnection.setRemoteDescription(object : SdpObserver {
            override fun onSetSuccess() {
                Log.d(TAG, "Remote answer set for viewer: $viewerId")
            }
            
            override fun onSetFailure(error: String?) {
                Log.e(TAG, "Failed to set remote answer: $error")
            }
            
            override fun onCreateSuccess(p0: SessionDescription?) {}
            override fun onCreateFailure(p0: String?) {}
        }, sdp)
    }
    
    fun addIceCandidate(viewerId: String, candidate: JSONObject) {
        val peerConnection = peerConnections[viewerId]
        if (peerConnection == null) {
            Log.e(TAG, "Peer connection not found for viewer: $viewerId")
            return
        }
        
        // Check if remote description is set before adding candidate
        if (peerConnection.remoteDescription == null) {
            Log.w(TAG, "Remote description not set yet for viewer: $viewerId, skipping ICE candidate")
            return
        }
        
        try {
            val iceCandidate = IceCandidate(
                candidate.getString("sdpMid"),
                candidate.getInt("sdpMLineIndex"),
                candidate.getString("candidate")
            )
            
            peerConnection.addIceCandidate(iceCandidate)
            Log.d(TAG, "ICE candidate added for viewer: $viewerId")
        } catch (e: Exception) {
            Log.e(TAG, "Error adding ICE candidate for viewer: $viewerId", e)
        }
    }
    
    fun removeViewerConnection(viewerId: String) {
        peerConnections[viewerId]?.let { pc ->
            pc.close()
            peerConnections.remove(viewerId)
            Log.d(TAG, "Peer connection removed for viewer: $viewerId")
        }
    }
    
    fun dispose() {
        if (isDisposed) {
            Log.d(TAG, "Already disposed, skipping")
            return
        }
        isDisposed = true
        
        Log.d(TAG, "Starting WebRTC disposal...")
        
        // Step 1: Stop video capturer first (async operation)
        try {
            videoCapturer?.stopCapture()
            Log.d(TAG, "Video capturer stopped")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping video capturer", e)
        }
        
        // Step 2: Dispose capturer
        try {
            videoCapturer?.dispose()
            Log.d(TAG, "Video capturer disposed")
        } catch (e: Exception) {
            Log.e(TAG, "Error disposing video capturer", e)
        }
        
        // Step 3: Dispose SurfaceTextureHelper (CRITICAL - must be before sources)
        try {
            surfaceTextureHelper?.dispose()
            Log.d(TAG, "SurfaceTextureHelper disposed")
        } catch (e: Exception) {
            Log.e(TAG, "Error disposing SurfaceTextureHelper", e)
        }
        
        // Step 4: Dispose tracks
        try {
            localVideoTrack?.dispose()
            localAudioTrack?.dispose()
            Log.d(TAG, "Tracks disposed")
        } catch (e: Exception) {
            Log.e(TAG, "Error disposing tracks", e)
        }
        
        // Step 5: Dispose sources
        try {
            localVideoSource?.dispose()
            localAudioSource?.dispose()
            Log.d(TAG, "Sources disposed")
        } catch (e: Exception) {
            Log.e(TAG, "Error disposing sources", e)
        }
        
        // Step 6: Close all peer connections
        peerConnections.values.forEach { pc ->
            try {
                pc.close()
            } catch (e: Exception) {
                Log.e(TAG, "Error closing peer connection", e)
            }
        }
        peerConnections.clear()
        Log.d(TAG, "Peer connections closed")
        
        // Step 7: Dispose factory
        try {
            peerConnectionFactory?.dispose()
            Log.d(TAG, "PeerConnectionFactory disposed")
        } catch (e: Exception) {
            Log.e(TAG, "Error disposing factory", e)
        }
        
        // Step 8: Release EglBase last
        try {
            eglBase?.release()
            Log.d(TAG, "EglBase released")
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing EglBase", e)
        }
        
        Log.d(TAG, "WebRTC service disposed successfully")
    }
}
