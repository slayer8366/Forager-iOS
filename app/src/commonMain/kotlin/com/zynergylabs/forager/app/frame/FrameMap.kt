package com.zynergylabs.forager.app.frame

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.Color
import com.zynergylabs.forager.app.domain.LocationFix
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.hypot
import kotlin.time.TimeSource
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
 * the slots ask ([MapFrameSlots.baseStyleFromServer], P2), the tile server's style; the slot's layers, then the dot on top.
 */
@Composable
internal fun rememberFrameMapState(state: MapScreenState, slots: MapFrameSlots): MapState =
    rememberMapState(baseStyle = frameBaseStyle(slots.baseStyleFromServer)) {
        OfflineAreaCircles() // P6a: the downloaded areas, under the slots' layers and the dot.
        slots.mapLayerSections.forEach { it() }
        FramePositionLayer(state)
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
    // The first-zoom reading (2026-12-20): the keeper's steps and the style's load, written for the probe only while probing.
    val trace = remember(state) { FollowTraceLog(state.readout) }
    val wiring = remember(camera) { FollowWiring({ state.isFollowing }, { state.isFollowing = it }, camera, FollowKeeper(trace::add)) }
    LaunchedEffect(mapState, state.readout.probing) {
        if (!state.readout.probing) return@LaunchedEffect
        mapState.events.collect { event ->
            when (event) {
                is MapEvent.StyleLoaded -> trace.style("loaded")
                is MapEvent.StyleLoadFailed -> trace.style("failed")
                else -> Unit
            }
        }
    }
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

/**
 * The first-zoom reading's log (UI tests' probe only; nothing is written unless [FrameLayoutReadout.probing]): the first
 * 12 follow steps and the last 12 (a long run of still-camera settles cannot push the launch's steps out), and the style's
 * load events, each with its time in ms since the frame's map was made, as the probe's `followTrace` and `style`.
 */
internal class FollowTraceLog(private val readout: FrameLayoutReadout) {
    private val start = TimeSource.Monotonic.markNow()
    private val first = ArrayList<String>()
    private val last = ArrayDeque<String>()
    private var count = 0

    fun add(step: String) {
        if (!readout.probing) return
        val entry = "$step@${start.elapsedNow().inWholeMilliseconds}"
        count++
        if (first.size < 12) {
            first += entry
        } else {
            last.addLast(entry)
            while (last.size > 12) last.removeFirst()
        }
        val skipped = count - first.size - last.size
        readout.followTrace = first.joinToString(",") +
            (if (skipped > 0) ",..$skipped.." else "") + (if (last.isEmpty()) "" else "," + last.joinToString(","))
    }

    fun style(what: String) {
        if (!readout.probing) return
        val now = "$what@${start.elapsedNow().inWholeMilliseconds}"
        readout.styleTrace = if (readout.styleTrace.isEmpty()) now else readout.styleTrace + "," + now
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
