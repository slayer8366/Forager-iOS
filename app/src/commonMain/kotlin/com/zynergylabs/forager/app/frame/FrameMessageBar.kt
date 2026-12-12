package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * The app's message bar (-245 "App's message bar"; Android's `MapChromeSnackbar` in `ScaffoldSnackbarHost`): Material's
 * snackbar layout, at 0.8 with the hairline over the map and opaque elsewhere, above the tab bar (above the home indicator
 * in fullscreen), inside the safe area. VoiceOver reads a new message as it appears.
 */
@Composable
internal fun BoxScope.FrameMessageBar(
    state: MapScreenState,
    colors: FrameColors,
    bottom: Dp,
    safeLeft: Dp,
    safeRight: Dp,
    /**
     * True while a sheet is up (the review's S5): the bar waits, not shown and its time not running, and shows when the
     * sheet closes. Drawn above the sheet it would cover the sheet's buttons at the bottom (J's stop sheet).
     */
    paused: Boolean = false,
) {
    val shown = state.messages.current
    LaunchedEffect(shown, paused) {
        if (paused) return@LaunchedEffect
        val millis = shown?.message?.duration?.millis ?: return@LaunchedEffect
        delay(millis)
        state.messages.expire(shown)
    }
    if (shown == null || paused) return
    val message = shown.message
    val overMap = state.tab == FrameTab.MAPS
    val shape = RoundedCornerShape(4.dp)
    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = bottom, start = safeLeft, end = safeRight)
            .padding(12.dp)
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .semantics { isTraversalGroup = true; liveRegion = LiveRegionMode.Polite }
            .testTag("frame.message")
            .clip(shape)
            .background(if (overMap) colors.chrome.copy(alpha = CHROME_OVER_MAP_ALPHA) else colors.chrome)
            .then(if (overMap) Modifier.border(1.dp, colors.hairline, shape) else Modifier)
            .keepsTouches(),
    ) {
        Row(Modifier.heightIn(min = 48.dp).padding(start = 16.dp, end = if (message.withDismiss) 0.dp else 8.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(
                message.text,
                Modifier.weight(1f).padding(vertical = 6.dp).testTag("frame.message.text"),
                style = TextStyle(color = colors.onChromeVariant, fontSize = 14.sp),
            )
            message.actionLabel?.let { label ->
                Box(
                    Modifier
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.Button) { state.messages.performAction() }
                        .padding(horizontal = 12.dp)
                        .testTag("frame.message.action"),
                    contentAlignment = Alignment.Center,
                ) { BasicText(label, style = TextStyle(color = colors.primary, fontSize = 14.sp, fontWeight = FontWeight.Medium)) }
            }
            if (message.withDismiss) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clickable(role = Role.Button) { if (state.readout.probing) state.readout.messageDismissTaps++; shown.handle.dismiss() }
                        .semantics { contentDescription = "Dismiss" }
                        .testTag("frame.message.dismiss"),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.size(14.dp)) {
                        val c = colors.onChromeVariant
                        drawLine(c, Offset(0f, 0f), Offset(size.width, size.height), 2.dp.toPx(), StrokeCap.Round)
                        drawLine(c, Offset(size.width, 0f), Offset(0f, size.height), 2.dp.toPx(), StrokeCap.Round)
                    }
                }
            }
        }
    }
}
