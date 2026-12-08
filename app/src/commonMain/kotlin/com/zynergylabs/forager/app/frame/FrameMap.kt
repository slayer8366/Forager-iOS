package com.zynergylabs.forager.app.frame

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.Color
import com.zynergylabs.forager.app.A2_LOCAL_STYLE_JSON
import com.zynergylabs.forager.app.domain.LocationFix
import kotlinx.coroutines.delay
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
            .collect { byGesture -> if (byGesture) state.isFollowing = false }
    }
    val fix = state.position.value
    LaunchedEffect(fix?.fix?.lat, fix?.fix?.lng, state.isFollowing) {
        val shown = fix ?: return@LaunchedEffect
        if (!state.isFollowing) return@LaunchedEffect
        val zoom = if (state.zoomedToPosition) null else FIRST_POSITION_ZOOM
        state.zoomedToPosition = true
        mapState.animateCamera(CameraUpdate(center = shown.mapPosition(), zoom = zoom))
    }
}
