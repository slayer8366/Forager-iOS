package com.zynergylabs.forager.app.frame

import com.zynergylabs.forager.app.map.TILE_SERVER_BASE
import com.zynergylabs.forager.app.map.TRAIL_STYLE_PATH
import org.maplibre.compose.resource.MapRequestInterceptor
import org.maplibre.compose.resource.MapResourceRequest
import platform.Foundation.NSProcessInfo

/*
 * P6b's simulator launch (debug binary, with the frame's UI-test probe): the product frame with the server's styles on and the
 * map runtime's request interceptor sending every map request to the UI tests' loopback server (OFFLINE_TEST_BASE, from the
 * environment; no file names it): the tile server's placeholder base, as P5's tests do, and Topo's and Street's tile hosts,
 * read from the two allowed templates ([mapTypeTileHost]) to the server's `/topo` and `/street` routes. No real host is
 * reached. The store is a fresh file each launch. The probe carries the map types' state, never a URL.
 */

/** The launch: the product frame, the server's styles, the loopback rewrite. */
const val MAP_TYPES_TEST_ARGUMENT = "frame-map-types-test"

/** Nothing stored before the launch, as on a new phone. */
const val MAP_TYPES_RESET_ARGUMENT = "frame-map-types-reset"

/** A stored key that names no type ("satellite", Android's removed type) before the launch. */
const val MAP_TYPES_GARBAGE_ARGUMENT = "frame-map-types-garbage"

/** Trail Map's style answered 404 (the server's route for it is renamed by the rewrite): the -1513 fallback. */
const val MAP_TYPES_TRAIL_FAILS_ARGUMENT = "frame-map-types-trail-fails"

/**
 * The guard's control (P6b): Topo's tiles go to the loopback server under another name for it ("localhost" in place of the
 * base's host, route /guard-control), which the guard must refuse as an outside host.
 */
const val MAP_TYPES_GUARD_CONTROL_ARGUMENT = "frame-map-types-guard-control"

/** Whether this launch is the map types' test: its argument, the frame's UI-test probe, a debug binary. */
fun mapTypesTestRequested(arguments: List<String>): Boolean =
    MAP_TYPES_TEST_ARGUMENT in arguments && frameProbeRequested(arguments)

/** Before the choice is read: the store reset or given an unknown key, as the arguments say. */
internal fun prepareMapTypesTestStore(arguments: List<String>, store: UserDefaultsMapTypeKeyStore) {
    if (MAP_TYPES_RESET_ARGUMENT in arguments) store.clear()
    if (MAP_TYPES_GARBAGE_ARGUMENT in arguments) store.write("satellite")
}

/** The interceptor for the launch, to the loopback server named by OFFLINE_TEST_BASE. */
fun mapTypesTestRewrite(arguments: List<String>): MapRequestInterceptor =
    MapTypesLoopbackRewrite(
        (NSProcessInfo.processInfo.environment["OFFLINE_TEST_BASE"] as? String)?.takeIf { it.isNotBlank() },
        trailFails = MAP_TYPES_TRAIL_FAILS_ARGUMENT in arguments,
        guardControl = MAP_TYPES_GUARD_CONTROL_ARGUMENT in arguments,
    )

/** The placeholder base, and Topo's and Street's hosts, to [base]; with [trailFails], Trail's style to a route that answers 404. */
internal class MapTypesLoopbackRewrite(
    private val base: String?,
    private val trailFails: Boolean,
    private val guardControl: Boolean = false,
) : MapRequestInterceptor {
    private val rasterRoutes = listOf(MapType.TOPO to "/topo", MapType.STREET to "/street").map { (type, route) -> mapTypeTileHost(type) to route }

    override fun rewriteUrl(request: MapResourceRequest): String? {
        val base = base ?: return null
        val url = request.url
        if (url.startsWith(TILE_SERVER_BASE)) {
            val path = url.removePrefix(TILE_SERVER_BASE)
            return if (trailFails && path.startsWith(TRAIL_STYLE_PATH)) "$base/style/missing.json" else base + path
        }
        if (guardControl && url.startsWith(mapTypeTileHost(MapType.TOPO) + "/")) {
            // The same server, named another way: an outside host to the guard.
            val host = base.substringAfter("://").substringBefore('/').substringBefore(':')
            return base.replaceFirst(host, "localhost") + "/guard-control/topo" + url.removePrefix(mapTypeTileHost(MapType.TOPO))
        }
        for ((host, route) in rasterRoutes) {
            if (url.startsWith("$host/")) return base + route + url.removePrefix(host)
        }
        return null
    }
}
