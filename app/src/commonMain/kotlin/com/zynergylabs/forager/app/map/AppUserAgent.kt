package com.zynergylabs.forager.app.map

/*
 * P6b (the owner, 2026-12-20: "Same as Android (Recommended)"): the one place the app's User-Agent is built, for every map
 * request (OpenStreetMap's tile policy asks apps to identify themselves, and the Street map depends on its servers). Android's
 * form, `net/AppUserAgent.kt` at pre-main 970abaac5: "Forager/<versionName> (Android <release>; <applicationId>; <CONTACT>)",
 * with iOS in place of Android. The contact is the app's public website and support address, as Android sends it; it is
 * never logged. The contact line below is the owner's allowance: the network tripwire allows exactly that line, by this file's
 * name and its whole text, and exactly its website in the binary. Any other URL in this file still fails.
 */

// Android's AppUserAgent.CONTACT, word for word.
const val APP_USER_AGENT_CONTACT = "+https://zynergy-labs.com; support@zynergy-labs.com"

/** "Forager/<version> (iOS <iosVersion>; <appId>; <contact>)" (Android's `AppUserAgent.build`, with iOS). */
fun appUserAgent(version: String, iosVersion: String, appId: String): String =
    "Forager/$version (iOS $iosVersion; $appId; $APP_USER_AGENT_CONTACT)"

/** [headers] with the app's [userAgent] as its one User-Agent (any other, of any case, taken out first). */
fun headersWithUserAgent(headers: Map<String, String>, userAgent: String): Map<String, String> =
    headers.filterKeys { !it.equals("User-Agent", ignoreCase = true) } + ("User-Agent" to userAgent)
