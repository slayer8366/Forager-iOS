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
        headersWithUserAgent(inner?.headers(request) ?: emptyMap(), userAgent)
}
