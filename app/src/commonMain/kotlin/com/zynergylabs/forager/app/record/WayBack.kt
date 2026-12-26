package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.domain.HopBand
import com.zynergylabs.forager.app.domain.RouteHome
import com.zynergylabs.forager.app.domain.RouteLine
import com.zynergylabs.forager.app.domain.nextRouteLine
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.routeHome

/**
 * What the map and the navigation display show of the way back (RECORD -305 answer 8, "Line, dot, distance"): [line] is
 * the shared [RouteLine] (the whole way back at Return, dimmed; the line ahead, bright; faded when withheld), [dot] the
 * newest fix the line was worked out from, [distanceHomeMeters] the distance home along the walked route, `null` while the
 * route is withheld (the display then says [RecordWords.ROUTE_UNAVAILABLE] and keeps the last line, faded).
 */
data class WayBackView(
    val line: RouteLine?,
    val dot: LatLng,
    val distanceHomeMeters: Double?,
    /** Counts the routes worked out on this return: the map's layers are made again only when it changes (review S8). */
    val version: Long = 0,
    /** The Start waypoint this way back was worked out to, or `null` for the track's first point (step 6 piece (a1)). */
    val originId: String? = null,
) {
    val isWithheld: Boolean get() = distanceHomeMeters == null
}

/**
 * One return's way back, as Android's ViewModel works it out on its route tick: the shared [routeHome] along the walked
 * track and on to the track's Start waypoint when it has one (step 6 piece (a1); Android's `origin`, the first point for a
 * track with none), its hop band carried to the next call, and the shared [nextRouteLine] for what the map keeps. One
 * instance per return; [clear] at the return's end.
 */
class WayBackTracker {
    private var line: RouteLine? = null
    private var hop: HopBand = HopBand.NONE
    private var version = 0L

    fun next(track: Track, current: LatLng, origin: Waypoint?): WayBackView {
        // The origin the route is worked out to, and the one the view reports: one value, so what is reported is what was used.
        val routedTo: Waypoint? = origin
        val home = routeHome(track, current, origin = routedTo, previousHopBand = hop)
        hop = when (home) {
            is RouteHome.Ahead -> home.hopBand
            is RouteHome.Withheld -> home.hopBand ?: hop
        }
        line = nextRouteLine(line, home)
        val next = WayBackView(line = line, dot = current, distanceHomeMeters = (home as? RouteHome.Ahead)?.routeMeters, version = version + 1, originId = routedTo?.id)
        version = next.version
        return next
    }

    fun clear() {
        line = null
        hop = HopBand.NONE
    }
}
