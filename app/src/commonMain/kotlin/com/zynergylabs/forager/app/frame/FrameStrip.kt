package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.round

/**
 * The top strip (Android's `CompactMapTopStrip`, portrait): a full-width card at 0.8 under the status bar, its readouts
 * inside the safe area, and the top card slot under a 1 dp line. Its readouts here are what this build can make true
 * (pre-build F3): no compass on iOS yet, and the dot's position in decimal degrees, dimmed when the dot is.
 */
@Composable
internal fun BoxScope.FrameStrip(
    state: MapScreenState,
    slots: MapFrameSlots,
    colors: FrameColors,
    safeTop: Dp,
    safeLeft: Dp,
    safeRight: Dp,
    onBottomMeasured: (Float) -> Unit,
) {
    val shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
    val style = TextStyle(color = colors.onChrome, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    Box(
        Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .onGloballyPositioned { onBottomMeasured(it.boundsInRoot().bottom) }
            .semantics { isTraversalGroup = true }
            .testTag("frame.strip")
            .clip(shape)
            .background(colors.chrome.copy(alpha = CHROME_OVER_MAP_ALPHA))
            .border(1.dp, colors.hairline, shape)
            .keepsTouches(),
    ) {
        Column(
            Modifier
                .padding(top = safeTop + 6.dp, start = safeLeft + 16.dp, end = safeRight + 16.dp, bottom = 10.dp)
                .semantics { isTraversalGroup = true }
                .testTag("frame.strip.content")
                .fillMaxWidth(),
        ) {
            // Android's strip: the heading on the first line, the position on its own line below it.
            // The three-dot button, when step 2 sets it, at the first line's right end (Android's, at the strip's right).
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText(STRIP_NO_COMPASS_TEXT, Modifier.weight(1f).testTag("frame.strip.heading"), style = style)
                val sections = slots.quickSettingsSections
                if (sections.isNotEmpty()) QuickSettingsButton(state, sections, colors)
            }
            val shown = state.position.value
            val dim = shown?.look == FramePositionLook.STALE || shown?.look == FramePositionLook.LAST_KNOWN
            BasicText(
                positionText(shown),
                Modifier.padding(top = 2.dp).testTag("frame.strip.position"),
                style = style.copy(color = if (dim) colors.onChrome.copy(alpha = 0.5f) else colors.onChrome),
            )
            slots.eveningLines?.let { lines -> Box(Modifier.padding(top = 2.dp)) { lines() } }
            slots.topCard?.let { card ->
                Box(Modifier.padding(vertical = 6.dp).fillMaxWidth().height(1.dp).background(colors.hairline))
                Box(Modifier.semantics { isTraversalGroup = true }.testTag("frame.topCard")) { card() }
            }
        }
    }
}

/**
 * The position as decimal degrees: five places for a fix that may act, three for a coarse one, so the figure claims no
 * more precision than the fix has; Android's no-fix words with none.
 */
internal fun positionText(shown: FramePosition?): String {
    shown ?: return STRIP_NO_FIX_TEXT
    val places = if (shown.look == FramePositionLook.APPROXIMATE) 3 else 5
    return "${decimal(shown.fix.lat, places)}, ${decimal(shown.fix.lng, places)}"
}

internal fun decimal(value: Double, places: Int): String {
    var scale = 1L
    repeat(places) { scale *= 10 }
    val scaled = round(abs(value) * scale).toLong()
    val sign = if (value < 0 && scaled != 0L) "-" else ""
    return "$sign${scaled / scale}.${(scaled % scale).toString().padStart(places, '0')}"
}
