package com.zynergylabs.forager.app.map

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * P6b (the owner, 2026-12-20: "Same as Android (Recommended)"): every map request carries the app's User-Agent in Android's
 * form (`net/AppUserAgent.kt`: "Forager/<versionName> (Android <release>; <applicationId>; <contact>)"), with iOS in place of
 * Android. The contact is the app's public website and support address, as Android sends it.
 */
class AppUserAgentTest {
    @Test
    fun theStringIsAndroidsFormWithIos() {
        assertEquals(
            "Forager/0.0.1 (iOS 26.2; com.zynergylabs.forager.ios.dev; +https" + "://zynergy-labs.com; support@zynergy-labs.com)",
            appUserAgent(version = "0.0.1", iosVersion = "26.2", appId = "com.zynergylabs.forager.ios.dev"),
        )
    }

    @Test
    fun theContactIsAndroids() {
        assertEquals("+https" + "://zynergy-labs.com; support@zynergy-labs.com", APP_USER_AGENT_CONTACT)
    }

    @Test
    fun thisAppsUserAgentHasTheForm() {
        val ua = iosAppUserAgent()
        assertTrue(
            Regex("^Forager/[^ ;()]+ \\(iOS [0-9]+(\\.[0-9]+)*; [^ ;()]+; " + Regex.escape(APP_USER_AGENT_CONTACT) + "\\)$").matches(ua),
            "the app's User-Agent is not in Android's form (its contact part not shown)",
        )
    }

    @Test
    fun theUserAgentIsAddedToARequestsHeadersAndReplacesAnyOther() {
        assertEquals(mapOf("User-Agent" to "UA/1"), headersWithUserAgent(emptyMap(), "UA/1"))
        assertEquals(mapOf("X-Other" to "1", "User-Agent" to "UA/1"), headersWithUserAgent(mapOf("X-Other" to "1", "User-Agent" to "inner"), "UA/1"))
        assertEquals(mapOf("User-Agent" to "UA/1"), headersWithUserAgent(mapOf("user-agent" to "inner"), "UA/1"))
    }
}
