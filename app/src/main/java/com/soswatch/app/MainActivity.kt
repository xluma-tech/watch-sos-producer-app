package com.soswatch.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.AnimationDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : Activity() {

    private lateinit var sosButton: FrameLayout
    private lateinit var rippleView: ImageView
    private lateinit var opacityHandler: Handler
    private var opacityDirection = 1 // 1 for increasing, -1 for decreasing
    private var currentOpacity = 0.6f

    private val requiredPermissions = arrayOf(
        Manifest.permission.CAMERA,
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.ACCESS_FINE_LOCATION
    )

    private val permissionsRequestCode = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        sosButton = findViewById(R.id.sosButton)
        rippleView = findViewById(R.id.rippleView)
        opacityHandler = Handler(Looper.getMainLooper())

        // Start animations
        startAnimations()

        sosButton.setOnClickListener {
            onSOSClicked()
        }

        requestAllPermissions()
    }

    private fun startAnimations() {
        // Start ripple animation
        val rippleAnimation = rippleView.drawable as? AnimationDrawable
        rippleAnimation?.start()

        // Start button opacity animation
        startOpacityAnimation()
    }

    private fun startOpacityAnimation() {
        opacityHandler.postDelayed(object : Runnable {
            override fun run() {
                // Update opacity: 0.6 to 1.0
                currentOpacity += (0.04f * opacityDirection)
                
                if (currentOpacity >= 1.0f) {
                    currentOpacity = 1.0f
                    opacityDirection = -1
                } else if (currentOpacity <= 0.6f) {
                    currentOpacity = 0.6f
                    opacityDirection = 1
                }
                
                sosButton.alpha = currentOpacity
                opacityHandler.postDelayed(this, 100)
            }
        }, 100)
    }

    private fun requestAllPermissions() {
        val missing = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), permissionsRequestCode)
        }
    }

    private fun onSOSClicked() {
        val hasCamera = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val hasMic = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val hasLocation = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

        if (!hasCamera || !hasMic || !hasLocation) {
            Toast.makeText(this, "Grant Camera, Microphone and Location permissions", Toast.LENGTH_SHORT).show()
            requestAllPermissions()
            return
        }

        startActivity(Intent(this, SOSStreamActivity::class.java))
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == permissionsRequestCode) {
            val granted = grantResults.count { it == PackageManager.PERMISSION_GRANTED }
            if (granted > 0) {
                Toast.makeText(this, "Permissions granted: $granted/${permissions.size}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        opacityHandler.removeCallbacksAndMessages(null)
    }
}

