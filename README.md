# Videxpulse Android Push Notification SDK

Official Kotlin/Android SDK for [Videxpulse](https://videxpulse.cloud) Push Notifications using **Firebase Cloud Messaging (FCM HTTP v1)**.

[![GitHub](https://img.shields.io/badge/GitHub-videxpulse--push--notification--android--sdk-blue)](https://github.com/muraliwebworld/videxpulse-push-notification-android-sdk)

---

## Prerequisites

1. **Videxpulse App & Firebase Settings:**
   - Sign up at [https://videxpulse.cloud/register](https://videxpulse.cloud/register) and create an app.
   - Open **App Settings → Firebase (FCM / n8n)**, enable **Firebase Push**, and upload/paste your **Firebase Service Account JSON** (downloaded from Firebase Console → Project Settings → Service accounts → Generate new private key).
2. **Android Project (`google-services.json`):**
   - Download `google-services.json` for your Android package name from Firebase Console and place it in `app/google-services.json`.
   - Apply the `com.google.gms.google-services` Gradle plugin in your app module.
3. **Backend Token Endpoint:**
   - Never embed your Videxpulse **Secret Key** (`vpsec_...`) in the Android app.
   - Expose an authenticated endpoint on your backend (Node.js/Express example below) that calls `POST https://videxpulse.cloud/api/apps/:appId/sdk-token` and returns `{ publishToken }`.

---

## Installation (Gradle / JitPack)

In your root `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}
```

In your app `build.gradle.kts`:

```kotlin
dependencies {
    implementation("com.github.muraliwebworld:videxpulse-push-notification-android-sdk:1.0.0")
}
```

---

## Quick Start

### 1. Backend Endpoint (Node.js / Express)

```js
app.get('/api/videxpulse/android-token', async (req, res) => {
  const response = await fetch(
    `https://videxpulse.cloud/api/apps/${process.env.VIDEXPULSE_APP_ID}/sdk-token`,
    {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'x-videxpulse-api-key': process.env.VIDEXPULSE_API_KEY,
        'x-videxpulse-secret-key': process.env.VIDEXPULSE_SECRET_KEY,
      },
      body: JSON.stringify({ platform: 'android' }),
    }
  );
  const data = await response.json();
  res.status(response.status).json(data);
});
```

### 2. Initialize & Register in `Application` / `MainActivity`

```kotlin
import com.videxpulse.sdk.VidexpulseClient
import com.videxpulse.sdk.VidexpulseConfig

VidexpulseClient.init(
    context = applicationContext,
    config = VidexpulseConfig(
        baseUrl = "https://videxpulse.cloud",
        appId = "app_your_app_id",
        publishTokenProvider = {
            // Fetch short-lived publishToken from your backend
            yourApi.fetchVidexpulseAndroidPublishToken()
        }
    )
)

// Register current device (and link multi-device user ID)
VidexpulseClient.registerDevice(deviceUserId = currentUser.id) { result ->
    result.onSuccess { device ->
        Log.d("Videxpulse", "Registered device: ${device.id}")
    }.onFailure { err ->
        Log.e("Videxpulse", "Registration failed", err)
    }
}
```

### 3. Android 13+ Notification Permission (`POST_NOTIFICATIONS`)

On Android 13 (API 33) and higher, request `Manifest.permission.POST_NOTIFICATIONS` before calling `VidexpulseClient.registerDevice(...)`. See [`sample-app/MainActivity.kt`](sample-app/MainActivity.kt).

---

## Features & API Reference

### Multi-Device User Linking (`deviceUserId`)
One logged-in user can have multiple active Android, iOS, and Web devices:
```kotlin
VidexpulseClient.setUserId("user_12345")
```

### Firebase Topics (Android)
```kotlin
VidexpulseClient.subscribeTopic("breaking-news")
VidexpulseClient.unsubscribeTopic("breaking-news")
```

### Unregister Device
```kotlin
VidexpulseClient.unregisterDevice()
```

### Automatic Click Tracking
`VidexpulseMessagingService` and `VidexpulseClickReceiver` automatically:
1. Render incoming FCM notifications (with optional image & click URL).
2. Report user clicks to `POST /api/sdk/events/click` so click counts appear in Videxpulse **Message Analytics**.
3. Open `clickUrl` in the browser or deep-link handler.

---

## License
MIT
