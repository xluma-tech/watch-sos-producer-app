package com.soswatch.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Location
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.os.Looper
import android.telephony.SmsManager
import android.util.Log
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.*
import com.soswatch.app.api.MockSOSApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class SOSStreamActivity : ComponentActivity() {

    private lateinit var cameraPreview: PreviewView
    private lateinit var statusText: TextView
    private lateinit var sessionText: TextView
    private lateinit var locationText: TextView
    private lateinit var stopButton: Button

    private var sessionId: String? = null
    private var isStreaming = false
    private var cameraExecutor: ExecutorService? = null
    private var audioRecord: AudioRecord? = null
    private var audioStreamJob: Job? = null
    
    // Location
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private var currentLocation: Location? = null
    private var smsSent = false
    
    // Contacts
    private var trustedContacts: List<Contact> = emptyList()

    companion object {
        private const val TAG = "SOSStreamActivity"
        private const val SAMPLE_RATE = 16000
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
        private const val LOCATION_UPDATE_INTERVAL = 5000L // 5 seconds
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sos_stream)

        trustedContacts = TrustedContacts.getContacts(this)

        initViews()
        initLocation()
        startSOSSession()
    }

    private fun initViews() {
        cameraPreview = findViewById(R.id.cameraPreview)
        statusText = findViewById(R.id.statusText)
        sessionText = findViewById(R.id.sessionText)
        locationText = findViewById(R.id.locationText)
        stopButton = findViewById(R.id.stopButton)

        stopButton.setOnClickListener {
            stopStreaming()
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
                    
                    // Send SMS on first location fix
                    if (!smsSent) {
                        sendEmergencySMS(location)
                        smsSent = true
                    }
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
        lifecycleScope.launch(Dispatchers.IO) {
            sessionId?.let { sid ->
                MockSOSApi.sendLocation(sid, location.latitude, location.longitude)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun sendEmergencySMS(location: Location) {
        if (trustedContacts.isEmpty()) return

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
            != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "SMS permission not granted")
            runOnUiThread {
                Toast.makeText(this, "SMS permission not granted", Toast.LENGTH_SHORT).show()
            }
            return
        }

        val googleMapsLink = "https://maps.google.com/?q=${location.latitude},${location.longitude}"
        val message = "SOS EMERGENCY! I need help! Location: $googleMapsLink"

        try {
            @Suppress("DEPRECATION")
            val smsManager = SmsManager.getDefault()
            val parts = smsManager.divideMessage(message)

            var sentCount = 0
            trustedContacts.forEach { contact ->
                try {
                    smsManager.sendMultipartTextMessage(contact.number, null, parts, null, null)
                    sentCount++
                    Log.d(TAG, "SMS sent to ${contact.name}")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to send SMS to ${contact.name}", e)
                }
            }

            runOnUiThread {
                Toast.makeText(this, "SOS sent to $sentCount contacts", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send SMS", e)
            runOnUiThread {
                Toast.makeText(this, "Failed to send SMS", Toast.LENGTH_SHORT).show()
            }
        }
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
            
            val result = MockSOSApi.startSOS()
            
            result.onSuccess { response ->
                sessionId = response.sessionId
                sessionText.text = "Session: ${response.sessionId}"
                statusText.text = "🔴 STREAMING"
                isStreaming = true
                
                startCameraStream()
                startAudioStream()
                startLocationUpdates()
            }.onFailure { error ->
                statusText.text = "Failed to connect"
                Toast.makeText(this@SOSStreamActivity, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    private fun startCameraStream() {
        cameraExecutor = Executors.newSingleThreadExecutor()
        
        // Use COMPATIBLE mode with TextureView for better support on Android 8.1
        cameraPreview.implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        cameraPreview.scaleType = PreviewView.ScaleType.FILL_CENTER
        
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                
                // Build preview use case
                val preview = Preview.Builder()
                    .build()
                
                val imageAnalyzer = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also {
                        it.setAnalyzer(cameraExecutor!!) { imageProxy ->
                            processFrame(imageProxy)
                        }
                    }
                
                // Try back camera first, fall back to front camera
                val cameraSelector = when {
                    cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> {
                        Log.d(TAG, "Using back camera")
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> {
                        Log.d(TAG, "Using front camera")
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    }
                    else -> {
                        Log.e(TAG, "No camera available")
                        runOnUiThread {
                            Toast.makeText(this, "No camera found on device", Toast.LENGTH_LONG).show()
                        }
                        return@addListener
                    }
                }
                
                // Unbind all before rebinding
                cameraProvider.unbindAll()
                
                // Bind use cases to camera
                val camera = cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageAnalyzer)
                
                // Connect preview to PreviewView AFTER binding
                preview.setSurfaceProvider(cameraPreview.surfaceProvider)
                
                Log.d(TAG, "Camera bound successfully, preview connected")
                
            } catch (e: Exception) {
                Log.e(TAG, "Camera initialization failed", e)
                runOnUiThread {
                    Toast.makeText(this, "Camera error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
            
        }, ContextCompat.getMainExecutor(this))
    }

    private fun processFrame(imageProxy: ImageProxy) {
        if (!isStreaming || sessionId == null) {
            imageProxy.close()
            return
        }

        val buffer = imageProxy.planes[0].buffer
        val data = ByteArray(buffer.remaining())
        buffer.get(data)
        
        lifecycleScope.launch(Dispatchers.IO) {
            sessionId?.let { sid ->
                MockSOSApi.sendVideoFrame(sid, data)
            }
        }
        
        imageProxy.close()
    }

    private fun startAudioStream() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) 
            != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "Audio permission not granted")
            return
        }

        val bufferSize = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
        
        try {
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                CHANNEL_CONFIG,
                AUDIO_FORMAT,
                bufferSize
            )
            
            audioRecord?.startRecording()
            
            audioStreamJob = lifecycleScope.launch(Dispatchers.IO) {
                val audioBuffer = ByteArray(bufferSize)
                
                while (isActive && isStreaming) {
                    val bytesRead = audioRecord?.read(audioBuffer, 0, bufferSize) ?: 0
                    
                    if (bytesRead > 0) {
                        sessionId?.let { sid ->
                            MockSOSApi.sendAudioData(sid, audioBuffer.copyOf(bytesRead))
                        }
                    }
                }
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Audio recording failed", e)
        }
    }

    private fun stopStreaming() {
        isStreaming = false
        
        lifecycleScope.launch {
            sessionId?.let { sid ->
                val result = MockSOSApi.stopSOS(sid)
                result.onSuccess { response ->
                    Log.d(TAG, "SOS stopped. Stats: ${response.totalVideoFrames} video, ${response.totalAudioPackets} audio, ${response.totalLocationUpdates} location")
                }
            }
            
            withContext(Dispatchers.Main) {
                cleanup()
                finish()
            }
        }
    }

    private fun cleanup() {
        stopLocationUpdates()
        audioStreamJob?.cancel()
        
        audioRecord?.apply {
            stop()
            release()
        }
        audioRecord = null
        
        cameraExecutor?.shutdown()
        cameraExecutor = null
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isStreaming) {
            isStreaming = false
            cleanup()
        }
    }
}
