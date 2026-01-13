package com.soswatch.app.api

import kotlinx.coroutines.delay
import java.util.UUID

/**
 * Mock API for SOS streaming functionality.
 * In production, replace with actual HTTP/WebSocket client calls.
 */
object MockSOSApi {
    
    private var activeSessionId: String? = null
    private var videoFrameCount = 0
    private var audioPacketCount = 0
    private var locationUpdateCount = 0
    
    /**
     * Mock: POST /api/start-sos
     * Returns a session ID for streaming
     */
    suspend fun startSOS(): Result<StartSOSResponse> {
        delay(500)
        
        val sessionId = UUID.randomUUID().toString().take(8)
        activeSessionId = sessionId
        videoFrameCount = 0
        audioPacketCount = 0
        locationUpdateCount = 0
        
        println("MockAPI: SOS session started - $sessionId")
        return Result.success(StartSOSResponse(sessionId = sessionId))
    }
    
    /**
     * Mock: POST /api/stream/{sessionId}/video
     * Sends video frame to server
     */
    suspend fun sendVideoFrame(sessionId: String, data: ByteArray): Result<StreamResponse> {
        delay(10)
        
        if (sessionId != activeSessionId) {
            return Result.failure(Exception("Invalid session ID"))
        }
        
        videoFrameCount++
        
        if (videoFrameCount % 30 == 0) { // Log every 30 frames (~1 second)
            println("MockAPI: Video frame #$videoFrameCount (${data.size} bytes)")
        }
        
        return Result.success(StreamResponse(success = true, bytesReceived = data.size, packetNumber = videoFrameCount))
    }
    
    /**
     * Mock: POST /api/stream/{sessionId}/audio
     * Sends audio data to server
     */
    suspend fun sendAudioData(sessionId: String, data: ByteArray): Result<StreamResponse> {
        delay(10)
        
        if (sessionId != activeSessionId) {
            return Result.failure(Exception("Invalid session ID"))
        }
        
        audioPacketCount++
        
        if (audioPacketCount % 20 == 0) { // Log every 20 packets (~1 second)
            println("MockAPI: Audio packet #$audioPacketCount (${data.size} bytes)")
        }
        
        return Result.success(StreamResponse(success = true, bytesReceived = data.size, packetNumber = audioPacketCount))
    }
    
    /**
     * Mock: POST /api/stream/{sessionId}/location
     * Sends location update to server
     */
    suspend fun sendLocation(sessionId: String, latitude: Double, longitude: Double): Result<LocationResponse> {
        delay(10)
        
        if (sessionId != activeSessionId) {
            return Result.failure(Exception("Invalid session ID"))
        }
        
        locationUpdateCount++
        println("MockAPI: Location #$locationUpdateCount - lat: $latitude, lng: $longitude")
        
        return Result.success(LocationResponse(success = true, updateNumber = locationUpdateCount))
    }
    
    /**
     * Mock: POST /api/stop-sos/{sessionId}
     * Ends the SOS session
     */
    suspend fun stopSOS(sessionId: String): Result<StopSOSResponse> {
        delay(200)
        
        val response = StopSOSResponse(
            success = true,
            totalVideoFrames = videoFrameCount,
            totalAudioPackets = audioPacketCount,
            totalLocationUpdates = locationUpdateCount
        )
        
        println("MockAPI: Session ended - Video: $videoFrameCount, Audio: $audioPacketCount, Location: $locationUpdateCount")
        
        activeSessionId = null
        videoFrameCount = 0
        audioPacketCount = 0
        locationUpdateCount = 0
        
        return Result.success(response)
    }
}

data class StartSOSResponse(
    val sessionId: String
)

data class StreamResponse(
    val success: Boolean,
    val bytesReceived: Int,
    val packetNumber: Int
)

data class LocationResponse(
    val success: Boolean,
    val updateNumber: Int
)

data class StopSOSResponse(
    val success: Boolean,
    val totalVideoFrames: Int,
    val totalAudioPackets: Int,
    val totalLocationUpdates: Int
)
