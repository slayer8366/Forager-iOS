package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Material's navigation rail width, Android's (`ForagerNavigationRail`). */
val RAIL_WIDTH = 80.dp

/** Android's `MAP_CARD_CORNER_RADIUS`: the rail's two inner corners. */
private val RAIL_INNER_CORNER = 16.dp

/**
 * The rail's items top to bottom: the tab bar's left-to-right order read from the bottom up (Android's
 * `RAIL_ORDER_TOP_TO_BOTTOM`, RECORD -1312 there: "List is on the left/bottom always"), so Tools, Journal, Maps.
 */
val RAIL_ORDER_TOP_TO_BOTTOM: List<FrameTab> = FrameTab.entries.reversed()

/**
 * The side rail in landscape (the owner, 2026-12-08: "Side rail, as Android"; RECORD -363: on the screen's right in both
 * rotations, Android's `mainWindowRailEdgeFor`): Android's `ForagerNavigationRail` (`AvailabilityNavigationUi.kt:236`). 80 pt,
 * the window's height, its surface reaching the screen's edge under the side inset and its items clear of it; at 0.8 over the
 * map and opaque beside a page; its two inner corners rounded and outlined; the items spread evenly over its height, each
 * the whole rail wide and at least 64 pt tall, a selectable tab as the tab bar's are. Changing tabs leaves fullscreen.
 */
@Composable
internal fun BoxScope.FrameRail(state: MapScreenState, colors: FrameColors, safeTop: Dp, safeBottom: Dp, safeRight: Dp) {
    val overMap = state.tab == FrameTab.MAPS
    val shape = RoundedCornerShape(topStart = RAIL_INNER_CORNER, bottomStart = RAIL_INNER_CORNER)
    Box(
        Modifier
            .align(Alignment.CenterStart) // PLANT P1: the rail on the left
            .fillMaxHeight()
            .width(RAIL_WIDTH + safeRight)
            .semantics { isTraversalGroup = true }
            .testTag("frame.rail")
            .clip(shape)
            .background(if (overMap) colors.chrome.copy(alpha = CHROME_OVER_MAP_ALPHA) else colors.chrome)
            .border(1.dp, colors.hairline, shape)
            .keepsTouches(),
    ) {
        Column(
            Modifier
                .padding(top = safeTop + 8.dp, bottom = safeBottom + 8.dp, end = safeRight)
                .width(RAIL_WIDTH)
                .fillMaxHeight()
                .semantics { isTraversalGroup = true }
                .testTag("frame.rail.content"),
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            RAIL_ORDER_TOP_TO_BOTTOM.forEach { tab ->
                val selected = state.tab == tab
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .selectable(selected = selected, role = Role.Tab) {
                            state.isFullscreen = false
                            state.isQuickSettingsOpen = false
                            state.tab = tab
                        }
                        .testTag(tab.tag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier
                            .size(width = 56.dp, height = 32.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) colors.indicator else colors.chrome.copy(alpha = 0f)),
                        contentAlignment = Alignment.Center,
                    ) { FrameIconGlyph(tab.icon, colors.onChrome) }
                    BasicText(
                        tab.label,
                        Modifier.padding(top = 4.dp),
                        style = TextStyle(
                            color = if (selected) colors.onChrome else colors.onChromeVariant,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                    )
                }
            }
        }
    }
}
