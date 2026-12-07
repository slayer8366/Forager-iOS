package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Android's 36 dp (`QUICK_SETTINGS_TAP_TARGET`), the owner's "36 pt, as Android" (-321 Q5). */
private val QUICK_SETTINGS_BUTTON = 36.dp

/**
 * The three-dot button (part 2's pre-build 1.2): a 36 pt square at the strip's first line's right end, taking touches
 * across its whole square (no clip, as Android's after its own finding), a dot at its corner while [FrameQuickSettings.marked].
 */
@Composable
internal fun QuickSettingsButton(state: MapScreenState, qs: FrameQuickSettings, colors: FrameColors) {
    Box(
        Modifier
            .size(QUICK_SETTINGS_BUTTON)
            .onGloballyPositioned {
                val b = it.boundsInRoot()
                state.readout.quickSettingsWidthPx = b.width
                state.readout.quickSettingsHeightPx = b.height
                state.readout.quickSettingsBottomPx = b.bottom
                state.readout.quickSettingsRightPx = b.right
            }
            .clickable(role = Role.Button) { state.isQuickSettingsOpen = true }
            .semantics { contentDescription = qs.label() }
            .testTag("frame.strip.quickSettings"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(20.dp)) {
            val r = 2.dp.toPx()
            for (i in 0..2) drawCircle(colors.onChrome, r, Offset(size.width / 2, size.height * (0.2f + 0.3f * i)))
        }
        if (qs.marked()) {
            Box(Modifier.align(Alignment.Center).offset(x = 6.dp, y = (-8).dp).size(6.dp).background(colors.primary, CircleShape))
        }
    }
}

/**
 * The panel the button opens ("A panel, as Android"): hanging from the button's bottom at the strip's right, at the map
 * chrome's 0.8 with the hairline, at most 320 pt wide. It stays open after a choice; a tap anywhere outside it, or the
 * content's `close()`, closes it.
 */
@Composable
internal fun BoxScope.QuickSettingsPanel(state: MapScreenState, slots: MapFrameSlots, colors: FrameColors, windowWidthPx: Float) {
    val qs = slots.quickSettings
    if (!state.isQuickSettingsOpen || qs == null) return
    val density = LocalDensity.current
    val scope = remember(state) { object : FrameQuickSettingsScope { override fun close() { state.isQuickSettingsOpen = false } } }
    Box(
        Modifier
            .fillMaxSize()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Close") {
                // PLANTED CONTROL (app-frame-part2-plant only, never merged): a tap outside no longer closes the panel.
            }
            .semantics { contentDescription = "Close" }
            .testTag("frame.quickSettings.outside"),
    )
    val top = with(density) { state.readout.quickSettingsBottomPx.coerceAtLeast(0f).toDp() }
    val end = with(density) { (windowWidthPx - state.readout.quickSettingsRightPx).coerceAtLeast(0f).toDp() }
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier
            .align(Alignment.TopEnd)
            .padding(top = top, end = end)
            .widthIn(max = 320.dp)
            .semantics { isTraversalGroup = true }
            .testTag("frame.quickSettings.panel")
            .background(colors.chrome.copy(alpha = CHROME_OVER_MAP_ALPHA), shape)
            .border(1.dp, colors.hairline, shape)
            .keepsTouches()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) { qs.content(scope) }
}
