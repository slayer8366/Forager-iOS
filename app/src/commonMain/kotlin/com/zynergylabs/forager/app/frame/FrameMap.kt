package com.zynergylabs.forager.app.frame

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.Color
import com.zynergylabs.forager.app.A2_LOCAL_STYLE_JSON
import com.zynergylabs.forager.app.domain.LocationFix
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlin.math.hypot
import kotlinx.coroutines.flow.distinctUntilChanged
import org.maplibre.compose.camera.CameraMoveReason
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.layers.LocationIndicatorDefaults
import org.maplibre.compose.layers.LocationIndicatorLayer
import org.maplibre.compose.map.MapState
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.style.BaseStyle
import org.maplibre.spatialk.geojson.Position
import org.maplibre.spatialk.units.extensions.meters

/** MapLibre's own location blue (`#4A90E2`) and last-known grey (`#A1B0C0`), as Android's dot uses them (`MapPosition.kt`). */
private val LOCATION_BLUE = Color(0xFF4A90E2)
private val LAST_KNOWN_GREY = Color(0xFFA1B0C0)

/** Android's first-activation zoom (`LiveLocationPuck.kt`, `FIRST_ACTIVATION_ZOOM`). */
private const val FIRST_POSITION_ZOOM = 16.0

/**
 * The map under the frame: A2-2's test style (one background layer, no tiles; the frame must not depend on tiles), the
 * slot's layers, then the dot on top.
 */
@Composable
internal fun rememberFrameMapState(state: MapScreenState, slots: MapFrameSlots): MapState =
    rememberMapState(baseStyle = BaseStyle.Json(A2_LOCAL_STYLE_JSON)) {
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
        if (given != null) {
            given.collect { state.accept(it) }
        } else {
            platform.foregroundFixes().collect { if (it is LocationFix.Update) state.accept(it) }
        }
    }
    LaunchedEffect(state.fixes) {
        while (true) {
            val wait = state.millisUntilPositionChanges() ?: break
            delay(wait + 1)
            state.tick()
        }
    }
    LaunchedEffect(mapState) {
        snapshotFlow { mapState.isCameraMoving && mapState.cameraMoveReason == CameraMoveReason.Gesture }
            .distinctUntilChanged()
            .collect { byGesture -> state.isFollowing = followAfterCameraMove(state.isFollowing, byGesture) }
    }
    // Following holds the camera on the dot (Android's TRACKING): a recentre the map cancelled is issued again when the
    // camera comes to rest off the dot, bounded (FollowKeeper).
    val keeper = remember { FollowKeeper() }
    val camera = remember(mapState, state) { MapFollowCamera(mapState, state) }
    LaunchedEffect(mapState) {
        snapshotFlow { mapState.isCameraMoving }
            .distinctUntilChanged()
            .collect { moving -> if (!moving) keeper.onCameraIdle(state.isFollowing, camera) }
    }
    val fix = state.position.value
    LaunchedEffect(fix?.fix?.lat, fix?.fix?.lng, state.isFollowing) {
        val shown = fix ?: return@LaunchedEffect
        if (!state.isFollowing) return@LaunchedEffect
        keeper.followStarted()
        val zoom = if (state.zoomedToPosition) null else FIRST_POSITION_ZOOM
        state.zoomedToPosition = true
        try {
            mapState.animateCamera(CameraUpdate(center = shown.mapPosition(), zoom = zoom))
        } catch (e: CancellationException) {
            // Cancelled by the map, not by this effect: once the camera is still, the keeper decides.
            currentCoroutineContext().ensureActive()
            snapshotFlow { mapState.isCameraMoving }.first { !it }
            keeper.onCameraIdle(state.isFollowing, camera)
        }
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

    override val gestureActive: Boolean
        get() = mapState.isCameraMoving && mapState.cameraMoveReason == CameraMoveReason.Gesture

    override suspend fun recentre() {
        val dot = state.position.value ?: return
        mapState.animateCamera(CameraUpdate(center = dot.mapPosition()))
    }
}
