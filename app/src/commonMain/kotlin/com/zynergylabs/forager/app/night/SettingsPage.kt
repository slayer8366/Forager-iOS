package com.zynergylabs.forager.app.night

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.verticalScroll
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

/** A pushed page's large title, as the Settings page drew it. */
@Composable
internal fun PageTitle(title: String) {
    val colors = frameColors()
    BasicText(
        title,
        Modifier.padding(top = 8.dp).semantics { heading() },
        style = TextStyle(color = colors.onPage, fontSize = 28.sp, fontWeight = FontWeight.Bold),
    )
}

/**
 * The Settings page under its back button (S5): the large title and the filled sections in Android's order in one scrolling
 * list (its scroll kept in [scroll] while the page is on the stack), and the footer pinned below the list. An empty slot draws
 * nothing.
 */
@Composable
internal fun ColumnScope.SettingsPageContent(settings: SettingsSlots, scroll: ScrollState) {
    Column(
        Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp)
            .testTag("settings.list"),
    ) {
        PageTitle(ToolsPageId.SETTINGS.title)
        settings.filledInOrder().forEach { (section, content) ->
            Box(Modifier.fillMaxWidth().testTag("settings.section.${section.slotName}")) { content() }
        }
        Box(Modifier.height(24.dp))
    }
    settings.footer?.let { footer ->
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).testTag("settings.footer")) { footer() }
    }
}

/** The Sources & credits page: its title, piece D's content, then the "Open-source software" row (the designer's 3.3). */
@Composable
internal fun ColumnScope.SourcesPageContent(settings: SettingsSlots, tools: ToolsState, scroll: ScrollState) {
    val colors = frameColors()
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(horizontal = 16.dp).testTag("sources.list"),
    ) {
        PageTitle(ToolsPageId.SOURCES_AND_CREDITS.title)
        settings.sourcesAndCreditsPage?.invoke()
        GroupedRows(colors, Modifier.padding(top = 24.dp)) {
            SettingsListRow(
                colors,
                Modifier
                    .clickable(role = Role.Button) { tools.push(ToolsPageId.OPEN_SOURCE) }
                    .testTag("sources.opensource"),
                label = ToolsPageId.OPEN_SOURCE.title,
                trailing = { RowGlyph(RowGlyphKind.FORWARD, colors.onChromeVariant) },
            )
        }
        Box(Modifier.height(24.dp))
    }
}

/** The Open-source software page: its title, then piece F's content. */
@Composable
internal fun ColumnScope.OpenSourcePageContent(settings: SettingsSlots, scroll: ScrollState) {
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(horizontal = 16.dp).testTag("opensource.list")) {
        PageTitle(ToolsPageId.OPEN_SOURCE.title)
        settings.openSourcePage?.invoke()
        Box(Modifier.height(24.dp))
    }
}

/**
 * Night Mode's section (RECORD -336: "Tools > Settings"; "Android's words, checkmarks"): the heading "Night Mode" and the rows
 * "Light", "Dark", "System Default" in Android's order, as an iPhone checkmark list; the chosen row carries the checkmark and
 * VoiceOver's "selected", the whole row is the target, and a choice shows at once and is stored. Unchanged in what it does;
 * now the Settings page's nightMode slot (S5).
 */
@Composable
internal fun NightModeSection(night: NightModeState) {
    val colors = frameColors()
    Column {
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

/** The "Sources & credits" row (Android's `SourcesAndCreditsPages.kt:122-135`): pushes its page. */
@Composable
internal fun SourcesAndCreditsRow(tools: ToolsState) {
    val colors = frameColors()
    GroupedRows(colors, Modifier.padding(top = 24.dp)) {
        SettingsListRow(
            colors,
            Modifier
                .clickable(role = Role.Button) { tools.push(ToolsPageId.SOURCES_AND_CREDITS) }
                .testTag("settings.sources"),
            label = ToolsPageId.SOURCES_AND_CREDITS.title,
            trailing = { RowGlyph(RowGlyphKind.FORWARD, colors.onChromeVariant) },
        )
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
internal fun SettingsListRow(
    colors: FrameColors,
    modifier: Modifier,
    label: String,
    leading: (@Composable () -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = MIN_TOUCH)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.let {
            it()
            Box(Modifier.size(12.dp))
        }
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
