package com.videxpulse.sdk

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

open class VidexpulseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        VidexpulseClient.registerDevice(fcmTokenOverride = token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val data = message.data
        val title = message.notification?.title ?: data["title"] ?: "Notification"
        val body = message.notification?.body ?: data["body"] ?: ""
        val clickUrl = data["clickUrl"] ?: message.notification?.clickAction ?: ""
        val notificationId = data["notificationId"] ?: ""
        val appId = data["appId"] ?: ""
        val deviceId = data["deviceId"] ?: VidexpulseClient.getDeviceId()
        val trackingClickUrl = data["trackingClickUrl"] ?: ""

        val clickIntent = Intent(this, VidexpulseClickReceiver::class.java).apply {
            putExtra(VidexpulseClickReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            putExtra(VidexpulseClickReceiver.EXTRA_APP_ID, appId)
            putExtra(VidexpulseClickReceiver.EXTRA_DEVICE_ID, deviceId)
            putExtra(VidexpulseClickReceiver.EXTRA_CLICK_URL, clickUrl)
            putExtra(VidexpulseClickReceiver.EXTRA_TRACKING_CLICK_URL, trackingClickUrl)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            this,
            (notificationId.ifBlank { System.currentTimeMillis().toString() }).hashCode(),
            clickIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cfg = VidexpulseClient.getConfig()
        val channelId = cfg?.defaultChannelId ?: "videxpulse_default"
        val channelName = cfg?.defaultChannelName ?: "General Notifications"
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_DEFAULT)
            manager.createNotificationChannel(channel)
        }

        val resolvedIcon = listOf(
            cfg?.smallIconResId ?: 0,
            resources.getIdentifier("ic_notification", "drawable", packageName),
            resources.getIdentifier("ic_stat_ic_notification", "drawable", packageName),
            applicationInfo.icon,
            android.R.drawable.ic_dialog_info
        ).firstOrNull { it != 0 } ?: android.R.drawable.ic_dialog_info

        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(resolvedIcon)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        manager.notify(System.currentTimeMillis().toInt(), builder.build())
    }
}
