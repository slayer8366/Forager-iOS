package com.zynergylabs.forager.app.night

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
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
import com.zynergylabs.forager.app.frame.FrameIcon
import com.zynergylabs.forager.app.frame.FrameIconGlyph
import com.zynergylabs.forager.app.frame.frameColors
import com.zynergylabs.forager.app.frame.keepsTouches

/**
 * The Tools tab's page (-245: Tools a real tab page; RECORD -336: "Tools > Settings"; step 5, piece B): its title, and Android's
 * rows that exist on the iPhone today, in Android's order (`AvailabilitySettingsUi.kt:286-301`): "Offline Maps", with the map
 * glyph and no chevron, which switches to the Journal tab on its Offline maps part ([onOfflineMaps]; -409 Q5: "Jump to
 * Journal's Offline maps"; not shown without it), and "Settings", which pushes the Settings page. Rows whose features do not
 * exist yet (Trip Planner, Map Layers) are not shown; no row is shown disabled (-409).
 *
 * The pages push three deep, iPhone's way (-245 "iPhone habits"): each slides in from the right over the one below and goes
 * back by its back button or a swipe from the left edge ([PushedPage]). The stack is kept in [tools], so a tab change leaves
 * it where it was (iPhone's tabs keep their own stack); the Tools tab's re-tap goes back to this page (MapScreenState.tapTab).
 */
@Composable
fun ToolsPage(
    tools: ToolsState,
    night: NightModeState,
    reduceMotion: Boolean,
    settings: SettingsSlots = remember(night, tools) { standardSettingsSlots(night, tools) },
    onOfflineMaps: (() -> Unit)? = null,
) {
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
        val stack = tools.stack
        Column(
            Modifier
                .padding(top = safeTop + 16.dp, start = safeLeft + 16.dp, end = safeRight + 16.dp)
                .verticalScroll(rememberScrollState())
                // Under a pushed page, Tools is out of VoiceOver's reach, as a page under a push is on iPhone.
                .then(if (stack.isNotEmpty()) Modifier.clearAndSetSemantics { } else Modifier),
        ) {
            BasicText(
                TOOLS_TITLE,
                Modifier.semantics { heading() },
                style = TextStyle(color = colors.onPage, fontSize = 28.sp, fontWeight = FontWeight.Bold),
            )
            GroupedRows(colors, Modifier.padding(top = 24.dp)) {
                if (onOfflineMaps != null) {
                    SettingsListRow(
                        colors,
                        Modifier.clickable(role = Role.Button) { onOfflineMaps() }.testTag("tools.offlineMaps"),
                        label = "Offline Maps",
                        leading = { FrameIconGlyph(FrameIcon.MAP, colors.onPage, Modifier.size(22.dp)) },
                        trailing = {},
                    )
                    RowSeparator(colors)
                }
                SettingsListRow(
                    colors,
                    Modifier
                        .clickable(role = Role.Button) { tools.push(ToolsPageId.SETTINGS) }
                        .testTag("tools.settings"),
                    label = ToolsPageId.SETTINGS.title,
                    trailing = { RowGlyph(RowGlyphKind.FORWARD, colors.onChromeVariant) },
                )
            }
        }
        // Each page in order, deeper above: on the stack it slides in to 0; taken off, it slides out to widthPx, then leaves.
        ToolsPageId.entries.forEach { page ->
            key(page) {
                val onStack = page in stack
                val offset = remember { Animatable(if (onStack) 0f else widthPx) }
                LaunchedEffect(onStack, widthPx, reduceMotion) {
                    val target = if (onStack) 0f else widthPx
                    if (reduceMotion) offset.snapTo(target) else offset.animateTo(target, spring(dampingRatio = 1f, stiffness = PUSH_STIFFNESS))
                }
                PageOffsetReadings(tools, page, offset, widthPx)
                if (onStack || offset.value < widthPx) {
                    PushedPage(
                        page = page,
                        onTop = page == tools.top,
                        offsetPx = offset,
                        widthPx = widthPx,
                        onBack = { tools.pop() },
                        reduceMotion = reduceMotion,
                    ) {
                        when (page) {
                            ToolsPageId.SETTINGS -> SettingsPageContent(settings, tools.scrollOf(page))
                            ToolsPageId.SOURCES_AND_CREDITS -> SourcesPageContent(settings, tools, tools.scrollOf(page))
                            ToolsPageId.OPEN_SOURCE -> OpenSourcePageContent(settings, tools.scrollOf(page))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Where [page]'s push stands, for the UI tests' probe: 0 in place, 1 off to the right; Settings' as [ToolsState.settingsOffsetFraction],
 * the top page's as [ToolsState.topOffsetFraction] (1 at the Tools page). Read live from the Animatable (the review's S4: a
 * SideEffect ran only when the page recomposed, never while the spring or a drag moved it).
 */
@Composable
private fun PageOffsetReadings(tools: ToolsState, page: ToolsPageId, offset: Animatable<Float, AnimationVector1D>, widthPx: Float) {
    LaunchedEffect(offset, widthPx) {
        snapshotFlow { offset.value to tools.top }.collect { (value, top) ->
            val fraction = if (widthPx > 0f) value / widthPx else 1f
            if (page == ToolsPageId.SETTINGS) tools.settingsOffsetFraction = fraction
            if (top == page) tools.topOffsetFraction = fraction
            if (top == null) tools.topOffsetFraction = 1f
        }
    }
}

/** About a third of a second to settle: iPhone's push is quick but seen. */
internal const val PUSH_STIFFNESS = 400f
