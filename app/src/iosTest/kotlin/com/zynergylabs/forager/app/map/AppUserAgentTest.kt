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

    /**
     * The owner, 2026-12-21: "Set it under the library (Recommended)". The User-Agent goes to the library's network layer
     * (MapNetworkAgent.swift), never through the header hook: the shipped FFI refuses a hook's "User-Agent" as a managed
     * header and then drops every header beside it (runtime.cpp:1465-1491, :3332-3333 at bindings/kotlin/v0.202610.0).
     */
    @Test
    fun theHooksHeadersNeverCarryAUserAgent() {
        assertEquals(emptyMap(), hookHeaders(emptyMap()))
        assertEquals(mapOf("X-Other" to "1"), hookHeaders(mapOf("X-Other" to "1", "User-Agent" to "inner")))
        assertEquals(emptyMap(), hookHeaders(mapOf("user-agent" to "inner")))
    }
}
