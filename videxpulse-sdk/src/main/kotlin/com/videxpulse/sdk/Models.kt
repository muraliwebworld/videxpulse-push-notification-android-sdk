package com.videxpulse.sdk

data class VidexpulseConfig(
    val baseUrl: String,
    val appId: String,
    val defaultChannelId: String = "videxpulse_default",
    val defaultChannelName: String = "General Notifications",
    val smallIconResId: Int = 0,
    val publishTokenProvider: suspend () -> String
) {
    val normalizedBaseUrl: String
        get() = baseUrl.trim().trimEnd('/')
}

data class VidexpulseDevice(
    val id: String,
    val appId: String,
    val platform: String,
    val provider: String,
    val status: String,
    val deviceUserId: String = ""
)
