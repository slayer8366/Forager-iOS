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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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

/** Apple's 44 pt minimum hit region (the review's S7): the button's touches, around the 36 pt square it draws. */
private val QUICK_SETTINGS_HIT = 44.dp

/**
 * The three-dot button (part 2's pre-build 1.2): a 36 pt square at the strip's first line's right end, as drawn and as laid
 * out; it takes touches across a 44 pt square centred on it (the review's S7: Apple's minimum, not left to Compose's own
 * widening), no clip. Its label is the first marked section's, else the first section's; a dot while any section is marked.
 */
@Composable
internal fun QuickSettingsButton(state: MapScreenState, sections: List<FrameQuickSettings>, colors: FrameColors) {
    val marked = sections.firstOrNull { it.marked() }
    val label = (marked ?: sections.first()).label()
    Box(
        Modifier
            .size(QUICK_SETTINGS_BUTTON)
            .onGloballyPositioned {
                val b = it.boundsInRoot()
                state.readout.quickSettingsWidthPx = b.width
                state.readout.quickSettingsHeightPx = b.height
                state.readout.quickSettingsBottomPx = b.bottom
                state.readout.quickSettingsRightPx = b.right
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(20.dp)) {
            val r = 2.dp.toPx()
            for (i in 0..2) drawCircle(colors.onChrome, r, Offset(size.width / 2, size.height * (0.2f + 0.3f * i)))
        }
        if (marked != null) {
            Box(Modifier.align(Alignment.Center).offset(x = 6.dp, y = (-8).dp).size(6.dp).background(colors.primary, CircleShape))
        }
        // The touches: a 44 pt square over the 36 pt one, centred, overhanging it by 4 pt each side; nothing drawn.
        Box(
            Modifier
                .requiredSize(QUICK_SETTINGS_HIT)
                .onGloballyPositioned { state.readout.quickSettingsHitWidthPx = it.size.width.toFloat() }
                .clickable(role = Role.Button) { state.isQuickSettingsOpen = true }
                .semantics { contentDescription = label }
                .testTag("frame.strip.quickSettings"),
        )
    }
}

/**
 * The panel the button opens ("A panel, as Android"): hanging from the button's bottom at the strip's right, at the map
 * chrome's 0.8 with the hairline, at most 320 pt wide; its sections in their order, a hairline between two. It stays open
 * after a choice; a tap anywhere outside it, or a section's `close()`, closes it.
 */
@Composable
internal fun BoxScope.QuickSettingsPanel(state: MapScreenState, slots: MapFrameSlots, colors: FrameColors, windowWidthPx: Float) {
    val sections = slots.quickSettingsSections
    if (!state.isQuickSettingsOpen || sections.isEmpty()) return
    val density = LocalDensity.current
    val scope = remember(state) { object : FrameQuickSettingsScope { override fun close() { state.isQuickSettingsOpen = false } } }
    Box(
        Modifier
            .fillMaxSize()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Close") {
                state.isQuickSettingsOpen = false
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
    ) {
        Column {
            sections.forEachIndexed { i, section ->
                if (i > 0) Box(Modifier.padding(vertical = 6.dp).fillMaxWidth().height(1.dp).background(colors.hairline))
                section.content(scope)
            }
        }
    }
}

/** The panel's open flag goes when its last section does (the review's S1), so a section added later does not open it. */
@Composable
internal fun QuickSettingsOpenReset(state: MapScreenState, slots: MapFrameSlots) {
    val none = slots.quickSettingsSections.isEmpty()
    LaunchedEffect(none) { if (none) state.isQuickSettingsOpen = false }
}
