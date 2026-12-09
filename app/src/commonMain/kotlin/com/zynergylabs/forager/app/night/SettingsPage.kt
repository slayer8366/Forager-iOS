package com.zynergylabs.forager.app.night

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zynergylabs.forager.app.frame.FrameColors
import com.zynergylabs.forager.app.frame.MIN_TOUCH
import com.zynergylabs.forager.app.frame.frameColors
import com.zynergylabs.forager.app.frame.keepsTouches
import kotlinx.coroutines.launch

/**
 * Settings, pushed from Tools (RECORD -336: "Tools > Settings"). It holds Night Mode: the heading "Night Mode" and the rows
 * "Light", "Dark", "System Default" in Android's order, as an iPhone checkmark list (RECORD -336: "Android's words,
 * checkmarks"); the chosen row carries the checkmark and VoiceOver's "selected", the whole row is the target, and a choice
 * shows at once and is stored. Night Maps is not here (RECORD -336: "With the real tiles").
 *
 * Back: the button at the top left, labelled with the page it returns to ("Tools"), or a swipe that starts at the left edge
 * (iPhone's own back gesture): past a third of the width, or flicked, it goes back; short of that it springs back.
 */
@Composable
internal fun SettingsPage(
    night: NightModeState,
    offsetPx: Animatable<Float, AnimationVector1D>,
    widthPx: Float,
    onBack: () -> Unit,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = frameColors()
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val insets = WindowInsets.safeDrawing
    val safeTop = with(density) { insets.getTop(density).toDp() }
    val safeLeft = with(density) { insets.getLeft(density, direction).toDp() }
    val safeRight = with(density) { insets.getRight(density, direction).toDp() }
    val scope = rememberCoroutineScope()
    val edgePx = with(density) { EDGE_SWIPE_ZONE.toPx() }
    val flickPx = with(density) { FLICK_SPEED.toPx() }
    // The back swipe is read on this outer box, which does not move: the finger is measured against the screen, not against
    // the page it is moving (run 48227368824, attempt 1: inside the moving page the measure fed back on itself, the page
    // jumped about under the finger and a long swipe could spring back; post-build section 21).
    Box(
        modifier
            .fillMaxSize()
            .pointerInput(widthPx) {
                // iPhone's back swipe: only a touch that starts within the edge zone at the left; everything else is the page's.
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (down.position.x > edgePx) return@awaitEachGesture
                    val tracker = VelocityTracker()
                    tracker.addPosition(down.uptimeMillis, down.position)
                    var dx = 0f
                    var dragging = false
                    var cancelled = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        tracker.addPosition(change.uptimeMillis, change.position)
                        dx = change.position.x - down.position.x
                        if (!change.pressed) {
                            // The review's S5: a touch the system cancelled is not a release. Compose hands a cancel over
                            // as a lift that is consumed already (SuspendingPointerInputFilter.onCancelPointerInput); a
                            // finger's lift here is not (nothing under the edge zone consumes it).
                            cancelled = change.isConsumed
                            break
                        }
                        if (dragging || dx > viewConfiguration.touchSlop) {
                            dragging = true
                            change.consume()
                            scope.launch { offsetPx.snapTo(dx.coerceIn(0f, widthPx)) }
                        }
                    }
                    if (!dragging) return@awaitEachGesture
                    val speed = tracker.calculateVelocity().x
                    if (backSwipeEndGoesBack(cancelled, dx, speed, widthPx, flickPx)) {
                        onBack()
                    } else if (reduceMotion) {
                        scope.launch { offsetPx.snapTo(0f) }
                    } else {
                        // PLANT (app-night-mode-plant-s4, never merged): a short drag no longer springs back; the page stays
                        // where the finger left it. Predicted red: ToolsPagePushTest.aShortSlowDragFromTheEdgeSpringsBackToZero
                        // and NightModeUITests' back-and-swipe test at "a short slow drag did not spring back", only.
                    }
                }
            },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { translationX = offsetPx.value }
                .background(colors.page)
                .keepsTouches()
                .semantics { isTraversalGroup = true }
                .testTag("settings.page"),
        ) {
            Column(Modifier.padding(top = safeTop, start = safeLeft, end = safeRight)) {
                Row(
                    Modifier
                        .padding(start = 4.dp)
                        .heightIn(min = MIN_TOUCH)
                        .widthIn(min = MIN_TOUCH)
                        .clickable(role = Role.Button, onClickLabel = "Back") { onBack() }
                        .semantics { contentDescription = "Tools" }
                        .testTag("settings.back")
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RowGlyph(RowGlyphKind.BACK, colors.primary)
                    BasicText("Tools", Modifier.padding(start = 2.dp), style = TextStyle(color = colors.primary, fontSize = 17.sp))
                }
                Column(Modifier.padding(horizontal = 16.dp)) {
                    BasicText(
                        "Settings",
                        Modifier.padding(top = 8.dp).semantics { heading() },
                        style = TextStyle(color = colors.onPage, fontSize = 28.sp, fontWeight = FontWeight.Bold),
                    )
                    BasicText(
                        "Night Mode",
                        Modifier.padding(top = 24.dp, start = 16.dp, bottom = 6.dp).semantics { heading() },
                        style = TextStyle(color = colors.onChromeVariant, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                    )
                    // One radio group, as Android's SettingsRadioRow rows (the review's S4).
                    GroupedRows(colors, Modifier.selectableGroup().testTag("settings.night.group")) {
                        AppThemeMode.entries.forEachIndexed { i, mode ->
                            if (i > 0) RowSeparator(colors)
                            val selected = night.mode == mode
                            SettingsListRow(
                                colors,
                                Modifier
                                    .selectable(selected = selected, role = Role.RadioButton) { night.choose(mode) }
                                    .testTag(nightModeRowTag(mode)),
                                label = mode.label,
                                trailing = { if (selected) RowGlyph(RowGlyphKind.CHECK, colors.primary) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The tag of [mode]'s row: `settings.night.light`, `.dark`, `.system_default`. */
fun nightModeRowTag(mode: AppThemeMode) = "settings.night.${mode.name.lowercase()}"

/** Where a back swipe may start: iPhone's edge. */
internal val EDGE_SWIPE_ZONE = 24.dp

/** A release this fast to the right goes back however short the drag (points per second). */
internal val FLICK_SPEED = 500.dp

/**
 * How a back swipe that ended goes: never back when the touch was [cancelled] (the review's S5: a system cancel is not a
 * release, whatever the distance), else as [backSwipeGoesBack].
 */
internal fun backSwipeEndGoesBack(cancelled: Boolean, dx: Float, speed: Float, widthPx: Float, flickPx: Float): Boolean =
    !cancelled && backSwipeGoesBack(dx, speed, widthPx, flickPx)

/** A back swipe that ended [dx] to the right at [speed] goes back if it passed a third of the page or was flicked right. */
internal fun backSwipeGoesBack(dx: Float, speed: Float, widthPx: Float, flickPx: Float): Boolean =
    dx > widthPx / 3f || (speed > flickPx && dx > 0f)

/** iPhone's grouped list: rows on one rounded card. */
@Composable
internal fun GroupedRows(colors: FrameColors, modifier: Modifier = Modifier, rows: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.chrome),
        content = rows,
    )
}

@Composable
internal fun RowSeparator(colors: FrameColors) {
    Box(Modifier.padding(start = 16.dp).fillMaxWidth().height(1.dp).background(colors.hairline))
}

/** One row: the label at the left, [trailing] at the right; the row itself is the target, at least [MIN_TOUCH] high. */
@Composable
internal fun SettingsListRow(colors: FrameColors, modifier: Modifier, label: String, trailing: @Composable () -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = MIN_TOUCH)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(label, Modifier.weight(1f), style = TextStyle(color = colors.onPage, fontSize = 17.sp))
        trailing()
    }
}

internal enum class RowGlyphKind { CHECK, FORWARD, BACK }

/** The checkmark, the forward chevron and the back chevron, drawn (no icon library on iOS, as `FrameIcons.kt`). */
@Composable
internal fun RowGlyph(kind: RowGlyphKind, color: Color) {
    Canvas(Modifier.size(20.dp)) {
        val u = size.width / 20f
        val path = Path()
        fun p(x: Float, y: Float) = Offset(x * u, y * u)
        val points = when (kind) {
            RowGlyphKind.CHECK -> listOf(p(4f, 10.5f), p(8f, 14.5f), p(16f, 5.5f))
            RowGlyphKind.FORWARD -> listOf(p(7f, 4f), p(13f, 10f), p(7f, 16f))
            RowGlyphKind.BACK -> listOf(p(13f, 4f), p(7f, 10f), p(13f, 16f))
        }
        path.moveTo(points[0].x, points[0].y)
        points.drop(1).forEach { path.lineTo(it.x, it.y) }
        drawPath(path, color, style = Stroke(width = 2.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
