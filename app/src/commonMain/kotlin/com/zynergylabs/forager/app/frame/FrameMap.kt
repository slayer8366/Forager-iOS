package com.zynergylabs.forager.app.frame

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.Color
import com.zynergylabs.forager.app.domain.LocationFix
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.hypot
import kotlinx.coroutines.flow.distinctUntilChanged
import org.maplibre.compose.camera.CameraMoveReason
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.layers.LocationIndicatorDefaults
import org.maplibre.compose.layers.LocationIndicatorLayer
import org.maplibre.compose.map.MapEvent
import org.maplibre.compose.map.MapState
import org.maplibre.compose.map.rememberMapState
import org.maplibre.spatialk.geojson.Position
import org.maplibre.spatialk.units.extensions.meters

/** MapLibre's own location blue (`#4A90E2`) and last-known grey (`#A1B0C0`), as Android's dot uses them (`MapPosition.kt`). */
private val LOCATION_BLUE = Color(0xFF4A90E2)
private val LAST_KNOWN_GREY = Color(0xFFA1B0C0)

/** Android's first-activation zoom (`LiveLocationPuck.kt`, `FIRST_ACTIVATION_ZOOM`). */
private const val FIRST_POSITION_ZOOM = 16.0

/**
 * The map under the frame: A2-2's test style (one background layer, no tiles; the frame must not depend on tiles), or, when
 * the slots ask ([MapFrameSlots.baseStyleFromServer], P2), the tile server's style for the map type [types] draws (P6b);
 * the slot's layers, then the dot on top. A change of type swaps the base style in place (the wrapper's `rememberMapState`
 * applies a new base style on recomposition), so the camera stays.
 */
@Composable
internal fun rememberFrameMapState(state: MapScreenState, slots: MapFrameSlots, types: FrameMapTypes): MapState =
    rememberMapState(baseStyle = frameBaseStyle(slots.baseStyleFromServer, types.drawn)) {
        OfflineAreaCircles() // P6a: the downloaded areas, under the slots' layers and the dot.
        slots.mapLayerSections.forEach { it() }
        FramePositionLayer(state)
    }

/**
 * P6b: the chosen map type, the one shown ([MapFrameSlots.shownMapType]), whether Trail fell back, whether the map draws from
 * the downloads ([MapFrameSlots.drawsFromDownloads]), and what is drawn.
 */
internal data class FrameMapTypes(val chosen: MapType, val shown: MapType, val trailFellBack: Boolean, val fromDownloads: Boolean = false) {
    val drawn: MapType get() = drawnMapType(chosen, shown, trailFellBack, fromDownloads)
    val chosenStandsAside: Boolean get() = chosenMapTypeStandsAside(chosen, shown, trailFellBack, fromDownloads)

    /**
     * Whether a failed style load now falls back (Android's `fallsBack`): only Trail chosen and shown, loaded from the server
     * ([fromServer]) online, not yet fallen back. Never from the downloads (Android's offline branch), never for a raster.
     */
    fun trailFailureFallsBack(fromServer: Boolean): Boolean =
        fromServer && !fromDownloads && chosen == MapType.TRAIL && shown == MapType.TRAIL && !trailFellBack
}

/** [FrameMapTypes] as the slots hold them now; with no choice installed, the chosen type is the shown one. */
@Composable
internal fun rememberFrameMapTypes(slots: MapFrameSlots): FrameMapTypes {
    val shown by slots.shownMapType.collectAsState()
    val chosen by (slots.mapTypeChoice?.chosen ?: slots.shownMapType).collectAsState()
    val fellBack by slots.trailFallback.fellBack.collectAsState()
    val fromDownloads by slots.drawsFromDownloads.collectAsState()
    return FrameMapTypes(chosen, shown, fellBack, fromDownloads)
}

/**
 * P6b: a failed style load while Trail Map is chosen, shown and loaded from the server falls back to Street's raster
 * ([TrailFallback]; Android's `OwnTrailFallback.onStyleLoadFailed`). The wrapper's reason is logged; it names no URL.
 */
@Composable
internal fun FrameMapTypeEffects(mapState: MapState, slots: MapFrameSlots, types: FrameMapTypes) {
    val current by rememberUpdatedState(types)
    val fromServer by rememberUpdatedState(slots.baseStyleFromServer)
    LaunchedEffect(mapState, slots) {
        mapState.events.collect { event ->
            if (event is MapEvent.StyleLoadFailed) {
                slots.trailFallback.onStyleLoadFailed(current.trailFailureFallsBack(fromServer), event.reason)
            }
        }
    }
}

internal fun FramePosition.mapPosition() = Position(longitude = fix.lng, latitude = fix.lat)

/** The dot: MapLibre's location indicator with the accuracy circle, in Android's look for the shown position. */
@Composable
private fun FramePositionLayer(state: MapScreenState) {
    val shown = state.position.value
    val colour = when (shown?.look) {
        FramePositionLook.LAST_KNOWN -> LAST_KNOWN_GREY
        else -> LOCATION_BLUE
    }
    // Stale is dimmed and approximate is soft, the circle stronger (Android: twice MapLibre's 15%).
    val dotAlpha = when (shown?.look) {
        FramePositionLook.STALE, FramePositionLook.APPROXIMATE -> 0.5f
        else -> 1f
    }
    val circleAlpha = if (shown?.look == FramePositionLook.APPROXIMATE) 0.3f else 0.15f
    LocationIndicatorLayer(
        id = "frame-position",
        location = shown?.mapPosition(),
        bearing = null,
        accuracyRadius = shown?.fix?.accuracyMeters?.takeIf { it.isFinite() && it >= 0f }?.toDouble()?.meters,
        bearingAccuracy = null,
        accuracyRadiusColor = colour.copy(alpha = circleAlpha),
        accuracyRadiusBorderColor = colour.copy(alpha = dotAlpha),
        topImage = LocationIndicatorDefaults.topImage(colour.copy(alpha = dotAlpha), Color.White.copy(alpha = dotAlpha)),
        bearingImage = null,
        shadowImage = LocationIndicatorDefaults.shadowImage(),
    )
}

/**
 * The camera and the fixes: the dot's fixes collected (J's when given, else the frame's own); the look re-judged when a
 * fix turns stale or lost; the camera following the dot from the first fix, at Android's zoom, until a gesture moves it.
 */
@Composable
internal fun FrameCameraEffects(state: MapScreenState, mapState: MapState, platform: FramePlatform) {
    val given = state.positionFixes
    LaunchedEffect(given, platform) {
        // Each fix shown also sets the strip's altitude (Android's no-barometer path, FrameAltitude.kt).
        suspend fun show(fix: LocationFix.Update) {
            state.accept(fix)
            state.altitudeMeters = frameAltitudeMeters(fix, platform.seaLevel)
        }
        if (given != null) {
            given.collect { show(it) }
        } else {
            platform.foregroundFixes().collect { if (it is LocationFix.Update) show(it) }
        }
    }
    LaunchedEffect(state.fixes) {
        while (true) {
            val wait = state.millisUntilPositionChanges() ?: break
            delay(wait + 1)
            state.tick()
        }
    }
    // Following holds the camera on the dot (Android's TRACKING): one wiring for both rules, fed every change of the camera's
    // motion in order, so a gesture's follow-off is handled before its rest (FollowWiring).
    val camera = remember(mapState, state) { MapFollowCamera(mapState, state) }
    val wiring = remember(camera) { FollowWiring({ state.isFollowing }, { state.isFollowing = it }, camera) }
    // Two collectors (the review's S3): a gesture ends follow at once, even while a settle below is suspended.
    LaunchedEffect(wiring) {
        snapshotFlow { mapState.isCameraMoving && mapState.cameraMoveReason == CameraMoveReason.Gesture }
            .distinctUntilChanged()
            .collect { wiring.onGesture(it) }
    }
    LaunchedEffect(wiring) {
        snapshotFlow { mapState.isCameraMoving }
            .distinctUntilChanged()
            .collect { moving -> if (!moving) wiring.onCameraStill() }
    }
    val fix = state.position.value
    LaunchedEffect(fix?.fix?.lat, fix?.fix?.lng, state.isFollowing) {
        if (fix == null || !state.isFollowing) return@LaunchedEffect
        wiring.follow()
    }
}

/** The frame's camera as [FollowKeeper] sees it: the dot measured against the camera's centre on screen. */
private class MapFollowCamera(private val mapState: MapState, private val state: MapScreenState) : FollowCamera {
    override fun dotOffCentrePt(): Float? {
        val dot = state.position.value ?: return null
        return runCatching {
            val a = mapState.screenLocationFromPosition(dot.mapPosition()) ?: return null
            val b = mapState.screenLocationFromPosition(mapState.cameraPosition.center) ?: return null
            hypot((a.x - b.x).value, (a.y - b.y).value)
        }.getOrNull()
    }

    override fun firstZoomOwed(): Boolean = !state.zoomedToPosition

    override suspend fun recentre() {
        val dot = state.position.value ?: return
        val zoom = if (state.zoomedToPosition) null else FIRST_POSITION_ZOOM
        mapState.animateCamera(CameraUpdate(center = dot.mapPosition(), zoom = zoom))
        // Only once an animation carrying the zoom has landed: a cancelled one leaves it owed (the review's S2).
        state.zoomedToPosition = true
    }

    override suspend fun awaitStill() {
        snapshotFlow { mapState.isCameraMoving }.first { !it }
    }
}
