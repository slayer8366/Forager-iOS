package com.zynergylabs.forager.app.map

import org.maplibre.compose.resource.MapRequestInterceptor
import org.maplibre.compose.resource.MapResourceRequest
import platform.Foundation.NSBundle
import platform.UIKit.UIDevice

/**
 * P6b: this app's User-Agent ([appUserAgent]) from the bundle's version (`CFBundleShortVersionString`), the iOS version and
 * the bundle id, as Android's `AppUserAgent.forThisApp` reads its versionName, release and applicationId. A value the bundle
 * lacks (a test executable has no app bundle) reads "unknown".
 */
fun iosAppUserAgent(): String {
    val bundle = NSBundle.mainBundle
    val version = (bundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String)?.takeIf { it.isNotBlank() } ?: "unknown"
    val appId = bundle.bundleIdentifier?.takeIf { it.isNotBlank() } ?: "unknown"
    return appUserAgent(version, UIDevice.currentDevice.systemVersion, appId)
}

/**
 * The map runtime's request hook: [inner]'s URL rewrite (a UI test's loopback rewrite; none in the product) and its headers
 * less any User-Agent ([hookHeaders]), with the diagnosis's probe header in test launches. The app's User-Agent is not set
 * here but under the library, by iosApp's MapNetworkAgent.swift (the owner, 2026-12-21): in the product this hook adds no
 * header at all.
 */
fun mapRequestHooks(inner: MapRequestInterceptor?): MapRequestInterceptor = object : MapRequestInterceptor {
    override fun rewriteUrl(request: MapResourceRequest): String? = inner?.rewriteUrl(request)

    override fun headers(request: MapResourceRequest): Map<String, String> =
        MapAgentDiag.probeHeaders(hookHeaders(inner?.headers(request) ?: emptyMap())).also { MapAgentDiag.onHeaders(it.keys) }
}

/**
 * Where iosApp's MapNetworkAgent.swift reports whether the library's network layer took the app's agent ("set", or
 * "absent: <why>"), for the probe's agentManager field. Called once, at launch, before the first map.
 */
fun reportMapNetworkAgent(state: String) {
    MapAgentDiag.agentManager = state
}

/**
 * P6b's User-Agent diagnosis (debug test launches only): turns [MapAgentDiag] on and installs a logger that hands every
 * maplibre-compose record to it and on to the platform's own logger, unchanged. Before the map runtime exists.
 */
@OptIn(org.maplibre.compose.util.DelicateMaplibreComposeApi::class)
fun installMapAgentDiag() {
    MapAgentDiag.enabled = true
    val platform = org.maplibre.compose.logging.MapLogging.platformLogger
    org.maplibre.compose.logging.MapLogging.logger = org.maplibre.compose.logging.MapLogger { record ->
        MapAgentDiag.onLog(record.message, record.throwable?.message)
        if (record.level >= platform.minLevel) platform.log(record)
    }
}
