package com.videxpulse.sdk

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri

class VidexpulseClickReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val notificationId = intent.getStringExtra(EXTRA_NOTIFICATION_ID) ?: ""
        val appId = intent.getStringExtra(EXTRA_APP_ID) ?: ""
        val deviceId = intent.getStringExtra(EXTRA_DEVICE_ID) ?: ""
        val clickUrl = intent.getStringExtra(EXTRA_CLICK_URL) ?: ""
        val trackingClickUrl = intent.getStringExtra(EXTRA_TRACKING_CLICK_URL) ?: ""

        VidexpulseClient.trackClickAsync(
            notificationId = notificationId,
            appId = appId,
            deviceId = deviceId,
            clickUrl = clickUrl,
            trackingClickUrl = trackingClickUrl
        )

        if (clickUrl.startsWith("http://") || clickUrl.startsWith("https://")) {
            val openIntent = Intent(Intent.ACTION_VIEW, Uri.parse(clickUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(openIntent)
        } else {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            if (launchIntent != null) {
                context.startActivity(launchIntent)
            }
        }
    }

    companion object {
        const val EXTRA_NOTIFICATION_ID = "videxpulse_notification_id"
        const val EXTRA_APP_ID = "videxpulse_app_id"
        const val EXTRA_DEVICE_ID = "videxpulse_device_id"
        const val EXTRA_CLICK_URL = "videxpulse_click_url"
        const val EXTRA_TRACKING_CLICK_URL = "videxpulse_tracking_click_url"
    }
}
