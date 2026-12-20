package com.zynergylabs.forager.app.map

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.maplibre.compose.resource.MapRequestInterceptor
import org.maplibre.compose.resource.MapResourceRequest
import platform.Foundation.NSProcessInfo

/**
 * P6b, the guard ([MapRequestGuard]) around [inner]: the URL [inner] gives (or the request's own) is checked against
 * [allowedBases]; outside them it goes to the tile base's refusal path instead, counted. With [allowedBases] null (the
 * product, a Release build, any launch that is not a test's) [inner] is returned unchanged.
 */
fun guardedMapRequests(inner: MapRequestInterceptor, allowedBases: List<String>?): MapRequestInterceptor {
    if (allowedBases == null) return inner
    return object : MapRequestInterceptor {
        override fun rewriteUrl(request: MapResourceRequest): String? {
            val rewritten = inner.rewriteUrl(request)?.takeIf { it.isNotBlank() }
            val url = rewritten ?: request.url
            return if (mapRequestRefused(url, allowedBases)) MapRequestGuard.process.refuse(url, TILE_SERVER_BASE) else rewritten
        }

        override fun headers(request: MapResourceRequest): Map<String, String> = inner.headers(request)
    }
}

/**
 * The bases a test launch's map may reach, or null when the guard is off: in a debug binary launched with [testArguments]
 * (the frame's UI-test probe, or a harness), the tile base and the UI tests' loopback bases from the environment.
 */
@OptIn(kotlin.experimental.ExperimentalNativeApi::class)
fun mapGuardBases(arguments: List<String>, testArguments: Set<String>): List<String>? {
    if (!kotlin.native.Platform.isDebugBinary || arguments.none { it in testArguments }) return null
    val env = NSProcessInfo.processInfo.environment
    return listOfNotNull(
        TILE_SERVER_BASE,
        (env["OFFLINE_TEST_BASE"] as? String)?.takeIf { it.isNotBlank() },
        (env["OFFLINE_TEST_DEAD_BASE"] as? String)?.takeIf { it.isNotBlank() },
    )
}

/** The harnesses' guard element (P6b): `offline.guard`, "outsideHostsRefused=N", read by their UI tests at each test's end. */
@androidx.compose.runtime.Composable
fun MapGuardProbe() {
    val hosts = MapRequestGuard.process.refusedHosts.collectAsState()
    androidx.compose.foundation.layout.Box(
        androidx.compose.ui.Modifier
            .size(1.dp)
            .semantics { contentDescription = "outsideHostsRefused=${hosts.value.size}" }
            .testTag("offline.guard"),
    )
}
