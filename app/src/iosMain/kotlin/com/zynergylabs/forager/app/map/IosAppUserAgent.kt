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
 * Every map request with the app's [userAgent] (Android sets it on every map request, `map/MapHttpClient.kt:28-34`), through
 * MapLibre Compose's header hook; [inner] (a UI test's loopback rewrite) keeps its URL rewrite and its other headers.
 */
fun mapRequestsWithUserAgent(inner: MapRequestInterceptor?, userAgent: String): MapRequestInterceptor = object : MapRequestInterceptor {
    override fun rewriteUrl(request: MapResourceRequest): String? = inner?.rewriteUrl(request)

    override fun headers(request: MapResourceRequest): Map<String, String> =
        MapAgentDiag.probeHeaders(headersWithUserAgent(inner?.headers(request) ?: emptyMap(), userAgent)).also { MapAgentDiag.onHeaders(it.keys) }
}

/** The diagnosis's positive control (debug test launches only): the hook returns the probe header alone, no User-Agent. */
const val AGENT_PROBE_ONLY_ARGUMENT = "frame-agent-probe-only"

/**
 * P6b's User-Agent diagnosis (debug test launches only): turns [MapAgentDiag] on and installs a logger that hands every
 * maplibre-compose record to it and on to the platform's own logger, unchanged. Before the map runtime exists.
 */
@OptIn(org.maplibre.compose.util.DelicateMaplibreComposeApi::class)
fun installMapAgentDiag(arguments: List<String>) {
    MapAgentDiag.enabled = true
    MapAgentDiag.probeOnly = AGENT_PROBE_ONLY_ARGUMENT in arguments
    val platform = org.maplibre.compose.logging.MapLogging.platformLogger
    org.maplibre.compose.logging.MapLogging.logger = org.maplibre.compose.logging.MapLogger { record ->
        MapAgentDiag.onLog(record.message, record.throwable?.message)
        if (record.level >= platform.minLevel) platform.log(record)
    }
}
