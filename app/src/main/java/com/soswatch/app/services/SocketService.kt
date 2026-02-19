package com.soswatch.app.services

import android.util.Log
import io.socket.client.IO
import io.socket.client.Socket
import java.net.URISyntaxException

class SocketService {
    var socket: Socket? = null
        private set
    
    companion object {
        private const val TAG = "SocketService"
        // TODO: Replace with your server URL
        private const val SERVER_URL = "https://stadium-streaming-demo-production.up.railway.app" // For Android emulator
        // private const val SERVER_URL = "http://YOUR_SERVER_IP:3000" // For real device
    }
    
    fun connect() {
        try {
            if (socket?.connected() == true) {
                Log.d(TAG, "Socket already connected")
                return
            }
            
            val options = IO.Options().apply {
                reconnection = true
                reconnectionAttempts = Int.MAX_VALUE
                reconnectionDelay = 1000
                reconnectionDelayMax = 5000
                timeout = 20000
            }
            
            socket = IO.socket(SERVER_URL, options)
            
            socket?.on(Socket.EVENT_CONNECT) {
                Log.d(TAG, "Socket connected: ${socket?.id()}")
            }
            
            socket?.on(Socket.EVENT_DISCONNECT) {
                Log.d(TAG, "Socket disconnected")
            }
            
            socket?.on(Socket.EVENT_CONNECT_ERROR) { args ->
                Log.e(TAG, "Connection error: ${args.getOrNull(0)}")
            }
            
            socket?.connect()
            Log.d(TAG, "Connecting to $SERVER_URL...")
            
        } catch (e: URISyntaxException) {
            Log.e(TAG, "Invalid server URL", e)
        } catch (e: Exception) {
            Log.e(TAG, "Error connecting socket", e)
        }
    }
    
    fun disconnect() {
        socket?.disconnect()
        socket?.off()
        socket = null
        Log.d(TAG, "Socket disconnected and cleaned up")
    }
    
    fun isConnected(): Boolean = socket?.connected() == true
}
