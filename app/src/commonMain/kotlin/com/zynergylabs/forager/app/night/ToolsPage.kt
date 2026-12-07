package com.zynergylabs.forager.app.night

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zynergylabs.forager.app.frame.frameColors
import com.zynergylabs.forager.app.frame.keepsTouches

/**
 * The Tools tab's page (-245: Tools a real tab page; RECORD -336: "Tools > Settings"): its title, as the frame's empty page
 * drew it, and one grouped row, "Settings", which pushes the Settings page. The push is iPhone's (-245 "iPhone habits" for
 * going back): Settings slides in from the right over Tools, and goes back by its back button or a swipe from the left edge.
 * Whether Settings is open is kept in [tools], so a tab change leaves it where it was (iPhone's tabs keep their own stack).
 */
@Composable
fun ToolsPage(tools: ToolsState, night: NightModeState, reduceMotion: Boolean) {
    val colors = frameColors()
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val insets = WindowInsets.safeDrawing
    val safeTop = with(density) { insets.getTop(density).toDp() }
    val safeLeft = with(density) { insets.getLeft(density, direction).toDp() }
    val safeRight = with(density) { insets.getRight(density, direction).toDp() }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(colors.page)
            .keepsTouches()
            .semantics { isTraversalGroup = true }
            .testTag("frame.page.tools"),
    ) {
        val widthPx = constraints.maxWidth.toFloat()
        val open = tools.settingsOpen
        Column(
            Modifier
                .padding(top = safeTop + 16.dp, start = safeLeft + 16.dp, end = safeRight + 16.dp)
                // Under an open Settings page, Tools is out of VoiceOver's reach, as a page under a push is on iPhone.
                .then(if (open) Modifier.clearAndSetSemantics { } else Modifier),
        ) {
            BasicText(
                "Tools",
                Modifier.semantics { heading() },
                style = TextStyle(color = colors.onPage, fontSize = 28.sp, fontWeight = FontWeight.Bold),
            )
            GroupedRows(colors, Modifier.padding(top = 24.dp)) {
                SettingsListRow(
                    colors,
                    Modifier
                        .clickable(role = Role.Button) { tools.settingsOpen = true }
                        .testTag("tools.settings"),
                    label = "Settings",
                    trailing = { RowGlyph(RowGlyphKind.FORWARD, colors.onChromeVariant) },
                )
            }
        }
        // The push: 0 is Settings in place, widthPx is off to the right. Kept across a rebuild by [tools].
        val offset = remember { Animatable(if (open) 0f else widthPx) }
        LaunchedEffect(open, widthPx, reduceMotion) {
            val target = if (open) 0f else widthPx
            if (reduceMotion) offset.snapTo(target) else offset.animateTo(target, spring(dampingRatio = 1f, stiffness = PUSH_STIFFNESS))
        }
        // Where the push stands, for the UI tests' probe: 0 in place, 1 off to the right. Read live from the Animatable
        // (the review's S4: a SideEffect here ran only when the page recomposed, never while the spring or a drag moved it).
        LaunchedEffect(offset, widthPx) {
            snapshotFlow { offset.value }.collect { tools.settingsOffsetFraction = if (widthPx > 0f) it / widthPx else 1f }
        }
        if (open || offset.value < widthPx) {
            SettingsPage(
                night = night,
                offsetPx = offset,
                widthPx = widthPx,
                onBack = { tools.settingsOpen = false },
                modifier = Modifier.graphicsLayer { translationX = offset.value },
            )
        }
    }
}

/** About a third of a second to settle: iPhone's push is quick but seen. */
internal const val PUSH_STIFFNESS = 400f
