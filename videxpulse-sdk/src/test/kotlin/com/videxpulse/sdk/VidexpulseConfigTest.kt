package com.videxpulse.sdk

import org.junit.Assert.assertEquals
import org.junit.Test

class VidexpulseConfigTest {
    @Test
    fun normalizedBaseUrlStripsTrailingSlashes() {
        val cfg = VidexpulseConfig(
            baseUrl = "https://videxpulse.cloud///",
            appId = "app_123",
            publishTokenProvider = { "token" }
        )
        assertEquals("https://videxpulse.cloud", cfg.normalizedBaseUrl)
    }
}
