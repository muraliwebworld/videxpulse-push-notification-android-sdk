package com.videxpulse.sdk

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object VidexpulseClient {
    private const val PREFS_NAME = "videxpulse_sdk_prefs"
    private const val KEY_DEVICE_ID = "device_id"
    private const val KEY_DEVICE_USER_ID = "device_user_id"
    private const val KEY_FCM_TOKEN = "fcm_token"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var config: VidexpulseConfig? = null

    fun init(context: Context, config: VidexpulseConfig) {
        this.appContext = context.applicationContext
        this.config = config
    }

    internal fun getConfig(): VidexpulseConfig? = config

    private fun prefs(): SharedPreferences? =
        appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getDeviceId(): String = prefs()?.getString(KEY_DEVICE_ID, "") ?: ""

    fun setUserId(deviceUserId: String, onComplete: ((Result<VidexpulseDevice>) -> Unit)? = null) {
        prefs()?.edit()?.putString(KEY_DEVICE_USER_ID, deviceUserId.trim())?.apply()
        registerDevice(deviceUserId = deviceUserId.trim(), onComplete = onComplete)
    }

    fun registerDevice(
        deviceUserId: String? = null,
        fcmTokenOverride: String? = null,
        onComplete: ((Result<VidexpulseDevice>) -> Unit)? = null
    ) {
        val cfg = config ?: run {
            onComplete?.invoke(Result.failure(IllegalStateException("VidexpulseClient.init() must be called first.")))
            return
        }

        scope.launch {
            val result = runCatching {
                val token = fcmTokenOverride?.takeIf { it.isNotBlank() }
                    ?: FirebaseMessaging.getInstance().token.await()

                val resolvedUserId = (deviceUserId ?: prefs()?.getString(KEY_DEVICE_USER_ID, "") ?: "").trim()
                val savedDeviceId = prefs()?.getString(KEY_DEVICE_ID, "") ?: ""

                val payload = JSONObject().apply {
                    put("appId", cfg.appId)
                    put("platform", "android")
                    put("provider", "fcm")
                    put("deviceId", savedDeviceId)
                    put("userId", resolvedUserId)
                    put("deviceUserId", resolvedUserId)
                    put("endpointOrToken", token)
                    put("deviceOs", "Android ${Build.VERSION.RELEASE}")
                    put("browserName", "${Build.MANUFACTURER} ${Build.MODEL}".trim())
                }

                val publishToken = cfg.publishTokenProvider()
                val response = postJson(
                    url = "${cfg.normalizedBaseUrl}/api/devices/register",
                    bearerToken = publishToken,
                    body = payload
                )

                val deviceJson = response.optJSONObject("device") ?: JSONObject()
                val device = VidexpulseDevice(
                    id = deviceJson.optString("id", savedDeviceId),
                    appId = deviceJson.optString("appId", cfg.appId),
                    platform = deviceJson.optString("platform", "android"),
                    provider = deviceJson.optString("provider", "fcm"),
                    status = deviceJson.optString("status", "active"),
                    deviceUserId = deviceJson.optString("deviceUserId", resolvedUserId)
                )

                prefs()?.edit()
                    ?.putString(KEY_DEVICE_ID, device.id)
                    ?.putString(KEY_FCM_TOKEN, token)
                    ?.putString(KEY_DEVICE_USER_ID, resolvedUserId)
                    ?.apply()

                device
            }
            withContext(Dispatchers.Main) {
                onComplete?.invoke(result)
            }
        }
    }

    fun unregisterDevice(onComplete: ((Result<Unit>) -> Unit)? = null) {
        val cfg = config ?: return
        scope.launch {
            val result = runCatching {
                val publishToken = cfg.publishTokenProvider()
                val payload = JSONObject().apply {
                    put("appId", cfg.appId)
                    put("deviceId", getDeviceId())
                    put("endpointOrToken", prefs()?.getString(KEY_FCM_TOKEN, "") ?: "")
                    put("status", "unsubscribed")
                }
                postJson(
                    url = "${cfg.normalizedBaseUrl}/api/devices/unregister",
                    bearerToken = publishToken,
                    body = payload
                )
                Unit
            }
            withContext(Dispatchers.Main) {
                onComplete?.invoke(result)
            }
        }
    }

    fun subscribeTopic(topic: String, onComplete: ((Result<Unit>) -> Unit)? = null) {
        scope.launch {
            val result = runCatching {
                FirebaseMessaging.getInstance().subscribeToTopic(topic.trim()).await()
                Unit
            }
            withContext(Dispatchers.Main) {
                onComplete?.invoke(result)
            }
        }
    }

    fun unsubscribeTopic(topic: String, onComplete: ((Result<Unit>) -> Unit)? = null) {
        scope.launch {
            val result = runCatching {
                FirebaseMessaging.getInstance().unsubscribeFromTopic(topic.trim()).await()
                Unit
            }
            withContext(Dispatchers.Main) {
                onComplete?.invoke(result)
            }
        }
    }

    internal fun trackClickAsync(
        notificationId: String,
        appId: String,
        deviceId: String,
        clickUrl: String,
        trackingClickUrl: String
    ) {
        if (notificationId.isBlank()) return
        val endpoint = trackingClickUrl.ifBlank {
            val base = config?.normalizedBaseUrl ?: return
            "$base/api/sdk/events/click"
        }
        scope.launch {
            runCatching {
                val payload = JSONObject().apply {
                    put("appId", appId.ifBlank { config?.appId ?: "" })
                    put("notificationId", notificationId)
                    put("deviceId", deviceId.ifBlank { getDeviceId() })
                    put("platform", "android")
                    put("provider", "fcm")
                    put("clickUrl", clickUrl)
                }
                postJson(url = endpoint, bearerToken = null, body = payload)
            }
        }
    }

    private fun postJson(url: String, bearerToken: String?, body: JSONObject): JSONObject {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            if (!bearerToken.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $bearerToken")
            }
        }

        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
            writer.write(body.toString())
        }

        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() } ?: "{}"
        if (code !in 200..299) {
            throw IllegalStateException("Videxpulse HTTP $code: $text")
        }
        return JSONObject(text.ifBlank { "{}" })
    }
}
