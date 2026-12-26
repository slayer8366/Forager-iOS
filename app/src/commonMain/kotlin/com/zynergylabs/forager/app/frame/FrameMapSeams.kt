package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpRect
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.interaction.MapInteractions
import org.maplibre.compose.map.MapState
import org.maplibre.spatialk.geojson.Position

/*
 * Step 6's frame seams (F-W; pre-build Labs/notes/ios-prebuild/2026-12-26-step6-waypoints.md, section 3.0): what the
 * waypoint pieces plug into the map frame. The slots themselves are in MapFrameSlots.kt; these are their types.
 */

/** A place on the map in degrees (WGS 84). */
data class FrameLatLng(val lat: Double, val lng: Double)

/**
 * The map bar's "+" row (Android's fifth and last row, after Layers: `MapIconBar.kt:156-166, 212`): its VoiceOver label and
 * its tap. Drawn only while installed ([MapFrameSlots.clusterAdd]); its bounds reach the overlay ([FrameMapOverlayScope.addRowBounds]).
 */
class FrameClusterAdd(val label: () -> String, val onClick: () -> Unit)

/**
 * Where a piece's map content is drawn, bottom to top, between the frame's own two: the downloaded areas' circles under all
 * of them and the dot over all of them (FrameMap.kt). Within a band, by key. [WAY_BACK] is order 0, the order the record
 * screen's way back has been installed at (`RecordFrameSlots.kt`, `addMapLayers(..., 0)`) and the old single `mapLayers`
 * slot's, so neither moves.
 */
enum class MapContentBand(val order: Int) {
    /** The track being walked. */
    WALKED_TRACK(-100),

    /** The way back's lines and the arrival ring. */
    WAY_BACK(0),

    /** Waypoints' pins and names, and a waypoint navigation's dashed line [the planner's order; the line is the waypoints']. */
    WAYPOINTS(100),
}

/** A tap on the map that no layer's own `onClick` took: where on the screen (map-local, the window's points) and, if known, where on the map. */
class FrameMapTap(val screenX: Dp, val screenY: Dp, val position: FrameLatLng?)

/** Four insets in points. */
data class FrameInsets(val top: Dp, val left: Dp, val bottom: Dp, val right: Dp)

/**
 * What the map overlay's content ([MapFrameSlots.mapOverlay]) is given. Every point and rectangle is in the window's points,
 * which are the overlay's own: it fills the window, as the map does. A rectangle is null while that part is not laid out
 * (off the Maps tab, the cluster minimised, no add row installed).
 */
interface FrameMapOverlayScope {
    /** Where [point] is on the screen now; null before the map can project. */
    fun screenLocationOf(point: FrameLatLng): DpOffset?

    /** The camera's centre: where a centre pin points. */
    val cameraCentre: FrameLatLng

    /** The window's safe area, as the frame places its chrome against it (UIKit's top in landscape). */
    val safeArea: FrameInsets

    /** What the frame's own controls keep clear of: the safe area, with the rail's width on the right and the tab bar's top at the bottom. */
    val clearArea: FrameInsets

    val stripBounds: DpRect?
    val clusterBounds: DpRect?

    /** The "+" row's 48 square, for the tile's anchor. */
    val addRowBounds: DpRect?

    val landscape: Boolean
}

/** The overlay's slot drawn over the map and under the chrome: nothing at all while empty. */
@Composable
internal fun FrameMapOverlayHost(slots: MapFrameSlots, scope: FrameMapOverlayScope) {
    val content = slots.mapOverlay ?: return
    Box(Modifier.fillMaxSize()) { scope.content() }
}

/** The frame's scope over its map state and its layout's readings (each read when asked, so a reader recomposes on a change). */
internal class FrameMapOverlayScopeImpl(
    private val mapState: MapState,
    private val density: Density,
    override val safeArea: FrameInsets,
    override val clearArea: FrameInsets,
    override val landscape: Boolean,
    private val strip: () -> Rect,
    private val cluster: () -> Rect,
    private val addRow: () -> Rect,
) : FrameMapOverlayScope {
    override fun screenLocationOf(point: FrameLatLng): DpOffset? =
        runCatching { mapState.screenLocationFromPosition(Position(longitude = point.lng, latitude = point.lat)) }.getOrNull()

    override val cameraCentre: FrameLatLng
        get() = mapState.cameraPosition.center.let { FrameLatLng(it.latitude, it.longitude) }

    override val stripBounds: DpRect? get() = strip().toDpRect(density)
    override val clusterBounds: DpRect? get() = cluster().toDpRect(density)
    override val addRowBounds: DpRect? get() = addRow().toDpRect(density)
}

/** Window pixels to points; [Rect.Zero] (not laid out) is null. */
internal fun Rect.toDpRect(density: Density): DpRect? =
    if (this == Rect.Zero) null else with(density) { DpRect(left.toDp(), top.toDp(), right.toDp(), bottom.toDp()) }

/**
 * The map's interactions: [MapInteractions.Standard] while no piece listens for empty taps (so the map's taps are as they are
 * today: a click callback makes every single tap wait out the double-tap timeout, `FeaturesClickHandler.kt:17-18`), else
 * Standard with an unhandled-click callback that tells [slots]' listeners. A layer's own `onClick` runs first and, if it
 * consumes the tap, no listener hears it (`FeatureClickDispatcher.kt`).
 */
internal fun frameMapInteractions(slots: MapFrameSlots, listening: Boolean): MapInteractions =
    if (!listening) {
        MapInteractions.Standard
    } else {
        MapInteractions(MapInteractions.Standard) {
            callbacks {
                click {
                    onUnhandled { event ->
                        val tap = FrameMapTap(event.screenOffset.x, event.screenOffset.y, event.position?.let { FrameLatLng(it.latitude, it.longitude) })
                        if (slots.mapTapped(tap)) ClickResult.Consume else ClickResult.Pass
                    }
                }
            }
        }
    }
