package com.zynergylabs.forager.app.frame

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import org.maplibre.compose.camera.CameraMoveReason
import org.maplibre.compose.map.MapState

/**
 * P6a (RECORD -390; the plan Labs/notes/ios-prebuild/2026-12-20-offline-draw-plan.md): the map's credit, as Android's
 * (`ui/map/MapCreditStrip.kt:18-95`, `ui/map/MapAttribution.kt:14-43`, Forager pre-main 970abaac5): a pill bottom-start over the
 * map, white small text on black at 0.55; it shows when the map is made and whenever its words change, one showing per text;
 * it fades [MAP_CREDIT_SHOWN_MILLIS] after it shows or at the first user pan or zoom since it showed, whichever is first,
 * never while a credit that must not fade is drawn (Android: OpenStreetMap's raster, Street, which the iPhone does not draw
 * yet: P6b). Drawn only; it takes no touch. Faded, it leaves VoiceOver too.
 *
 * Words only for what is drawn (the owner, 2026-12-20: the server style turns on only when the real address is set): Trail
 * Map's "Protomaps © OpenStreetMap" while the tile server's style is drawn; nothing over today's one-colour test map, which
 * draws no one's data.
 */

/** OSMF's attribution guidelines: the credit may fade "automatically after five seconds" (`MapCreditStrip.kt:95`). */
const val MAP_CREDIT_SHOWN_MILLIS = 5_000L

/** Trail Map's credit (`map/OfflineStyle.kt:28`, `TrailStyle.kt` `TRAIL_STYLE_ATTRIBUTION`). */
const val TRAIL_MAP_CREDIT = "Protomaps © OpenStreetMap"

const val FRAME_CREDIT_TAG = "frame.credit"

/** The credit for what the map draws: Trail Map's while the tile server's style is drawn, else none (P6b adds Topo and Street). */
fun mapCreditFor(serverStyleDrawn: Boolean): String? = if (serverStyleDrawn) TRAIL_MAP_CREDIT else null

/**
 * Android's fade rule (`MapCreditStrip.kt:63`): shown while it must never fade, else until its time is out or the first user
 * pan or zoom since this showing began.
 */
fun mapCreditShown(neverFades: Boolean, timedOut: Boolean, gesturesSinceShowing: Int): Boolean =
    neverFades || (!timedOut && gesturesSinceShowing == 0)

/** One showing of the credit: a class, so two showings are never equal (`MapCreditStrip.kt:74`). */
private class CreditShowing(val gesturesAtStart: Int)

/**
 * The credit over the frame's map: [text] (none draws nothing), [neverFades] for a credit the tiles require kept, and the
 * user's pans and zooms counted from [mapState] (the camera moved for a gesture; never following the dot).
 */
@Composable
fun FrameCredit(text: String?, neverFades: Boolean, mapState: MapState, modifier: Modifier = Modifier) {
    if (text == null) return
    var gestures by remember { mutableIntStateOf(0) }
    LaunchedEffect(mapState) {
        snapshotFlow { mapState.isCameraMoving && mapState.cameraMoveReason == CameraMoveReason.Gesture }
            .distinctUntilChanged()
            .collect { moving -> if (moving) gestures++ }
    }
    val showing = remember(text, neverFades) { CreditShowing(gesturesAtStart = gestures) }
    var timedOut by remember(showing) { mutableStateOf(false) }
    LaunchedEffect(showing) {
        delay(MAP_CREDIT_SHOWN_MILLIS)
        timedOut = true
    }
    val shown = mapCreditShown(neverFades, timedOut, gestures - showing.gesturesAtStart)
    val alpha by animateFloatAsState(if (shown) 1f else 0f, animationSpec = tween(300), label = "frame-credit-fade")
    BasicText(
        text,
        modifier
            .then(if (shown) Modifier.testTag(FRAME_CREDIT_TAG) else Modifier.clearAndSetSemantics {})
            .graphicsLayer { this.alpha = alpha }
            .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(percent = 50))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        style = TextStyle(color = Color.White, fontSize = 11.sp),
    )
}
