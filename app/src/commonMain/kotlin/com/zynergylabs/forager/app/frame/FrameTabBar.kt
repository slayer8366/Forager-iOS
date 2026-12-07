package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The tab bar (-245: Maps, Journal and Tools, Tools a real page): at the bottom, at 0.8 over the map and opaque over a page,
 * its items above the home indicator. Changing tabs leaves fullscreen, as Android's tab change does.
 */
@Composable
internal fun BoxScope.FrameTabBar(
    state: MapScreenState,
    colors: FrameColors,
    safeBottom: Dp,
    safeLeft: Dp,
    safeRight: Dp,
    onTopMeasured: (Float) -> Unit,
) {
    val overMap = state.tab == FrameTab.MAPS
    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .onGloballyPositioned { onTopMeasured(it.boundsInRoot().top) }
            .semantics { isTraversalGroup = true }
            .testTag("frame.tabbar")
            .background(if (overMap) colors.chrome.copy(alpha = CHROME_OVER_MAP_ALPHA) else colors.chrome)
            .keepsTouches(),
    ) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline))
        Row(
            Modifier
                .padding(bottom = safeBottom, start = safeLeft, end = safeRight)
                .semantics { isTraversalGroup = true }
                .testTag("frame.tabbar.content")
                .fillMaxWidth()
                .height(64.dp),
        ) {
            FrameTab.entries.forEach { tab ->
                val selected = state.tab == tab
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(selected = selected, role = Role.Tab) {
                            state.isFullscreen = false
                            state.tab = tab
                        }
                        .testTag(tab.tag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier
                            .size(width = 56.dp, height = 28.dp)
                            .clip(RoundedCornerShape(14.dp))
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

/** Journal and Tools, empty in this build (the dispatch: "Journal and Tools empty for now"): the page and its title. */
@Composable
internal fun FramePage(tab: FrameTab, colors: FrameColors, safeTop: Dp, safeLeft: Dp) {
    Box(
        Modifier
            .fillMaxSize()
            .background(colors.page)
            .keepsTouches()
            .semantics { isTraversalGroup = true }
            .testTag("frame.page.${tab.name.lowercase()}"),
    ) {
        BasicText(
            tab.label,
            Modifier.padding(top = safeTop + 16.dp, start = safeLeft + 16.dp).semantics { heading() },
            style = TextStyle(color = colors.onPage, fontSize = 28.sp, fontWeight = FontWeight.Bold),
        )
    }
}
