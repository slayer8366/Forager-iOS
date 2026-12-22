package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.maplibre.compose.map.MapState

/**
 * Only with the launch argument `frame-ui-test` (pre-build section 6): one element, `frame.probe`, whose label carries what
 * a UI test cannot read from the screen: the dot's fix and screen point, the camera, whether it follows, the appearance,
 * and the platform's [extra] (the window's safe area from UIKit). It takes no touch and draws nothing.
 */
@Composable
internal fun FrameProbe(state: MapScreenState, mapState: MapState, colors: FrameColors, windowKey: Any, extra: () -> String) {
    // [windowKey] (the window's size and insets) changes on a turn, so the label is rebuilt with UIKit's new insets.
    val camera = mapState.cameraPosition
    val shown = state.position.value
    val point = shown?.let { mapState.screenLocationFromPosition(it.mapPosition()) }
    val label = buildString {
        append(extra())
        append(";window=$windowKey")
        if (shown != null) {
            append(";dotLat=${shown.fix.lat};dotLng=${shown.fix.lng};look=${shown.look}")
        }
        if (point != null) append(";dotX=${point.x.value};dotY=${point.y.value}")
        append(";follow=${if (state.isFollowing) 1 else 0}")
        // The first-zoom reading (2026-12-20): whether the first zoom is still owed, the follow's last steps, the style's load.
        append(";zoomOwed=${if (state.zoomedToPosition) 0 else 1}")
        if (state.followTestHoldMeasureMillis != null) append(";measureHeld=${if (state.followTestMeasureHeld) 1 else 0}")
        append(";followTrace=${state.readout.followTrace.ifEmpty { "none" }};style=${state.readout.styleTrace.ifEmpty { "none" }}")
        append(";credit=${state.readout.creditTrace.text}")
        append(";cameraLat=${camera.center.latitude};cameraLng=${camera.center.longitude};bearing=${camera.bearing}")
        append(";dark=${if (colors.dark) 1 else 0}")
    }
    Box(Modifier.size(1.dp).semantics { contentDescription = label }.testTag("frame.probe"))
}
