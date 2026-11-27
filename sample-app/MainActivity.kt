package com.example.videxpulsesample

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.videxpulse.sdk.VidexpulseClient
import com.videxpulse.sdk.VidexpulseConfig

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                registerWithVidexpulse()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        VidexpulseClient.init(
            context = applicationContext,
            config = VidexpulseConfig(
                baseUrl = "https://videxpulse.cloud",
                appId = "app_your_app_id",
                publishTokenProvider = {
                    // Replace with a real network call to your backend endpoint
                    "replace_with_backend_publish_token"
                }
            )
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (granted) {
                registerWithVidexpulse()
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            registerWithVidexpulse()
        }
    }

    private fun registerWithVidexpulse() {
        VidexpulseClient.registerDevice(deviceUserId = "user_12345") { result ->
            result.onSuccess { device ->
                Log.d("VidexpulseSample", "Registered deviceId=${device.id}")
            }.onFailure { err ->
                Log.e("VidexpulseSample", "Failed to register", err)
            }
        }
    }
}
