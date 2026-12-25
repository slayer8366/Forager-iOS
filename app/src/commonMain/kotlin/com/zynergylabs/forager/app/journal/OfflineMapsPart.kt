package com.zynergylabs.forager.app.journal

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zynergylabs.forager.app.domain.OfflineRegionSummary
import com.zynergylabs.forager.app.frame.FrameColors
import com.zynergylabs.forager.app.frame.MIN_TOUCH
import com.zynergylabs.forager.app.offline.UnreadableArea
import kotlin.math.roundToInt

const val OFFLINE_PICKER_TAG = "journal.offline.picker"
const val OFFLINE_HEADING_TAG = "journal.offline.heading"
const val OFFLINE_BUDGET_TAG = "journal.offline.budget"
const val OFFLINE_ERROR_TAG = "journal.offline.error"
fun offlineRowTag(id: Long) = "journal.offline.row.$id"
fun offlineRowDeleteTag(id: Long) = "journal.offline.row.$id.delete"
fun offlineRowSwipeDeleteTag(id: Long) = "journal.offline.row.$id.swipeDelete"
fun offlineRowStaleTag(id: Long) = "journal.offline.row.$id.stale"
fun offlineRowUnreadableTag(id: Long) = "journal.offline.row.$id.unreadable"

/** The revealed Delete's width; a swipe past [FULL_SWIPE_SHARE] of the row's width deletes at once (the tracks' rows). */
private val REVEAL_WIDTH = 88.dp
private const val FULL_SWIPE_SHARE = 0.6f

/** The offline part's own pieces, as the Journal holds them: the list's state and P5's slots. */
class JournalOffline(val state: OfflineMapsState, val slots: OfflineMapsSlots)

/**
 * The Journal's Offline maps part (P4), laid out as Android's panel (`AvailabilityOfflineMapsUi.kt:296-315`): P5's picker at
 * the top, a divider, then "Downloaded Maps" (`OfflineRegionsList.kt:75-170`): the tile budget line, a read or delete failure
 * (neutral, as Android's), the empty line or the rows. The whole part scrolls as one, as Android's panel. Read when shown
 * and again on each download's end.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OfflineMapsPart(
    offline: JournalOffline,
    colors: FrameColors,
    padding: PaddingValues,
    sides: Modifier,
    onOpenDetails: (Long) -> Unit,
) {
    val state = offline.state
    LaunchedEffect(Unit) {
        state.load()
        state.follow(offline.slots.downloadsEnded)
    }
    var openRow by remember { mutableStateOf<Long?>(null) }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = padding.calculateBottomPadding() + 8.dp),
    ) {
        offline.slots.Picker(sides.fillMaxWidth().testTag(OFFLINE_PICKER_TAG))
        Box(sides.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().height(1.dp).background(colors.hairline.copy(alpha = 0.3f)))
        Column(sides.padding(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BasicText(DOWNLOADED_MAPS_HEADING, Modifier.semantics { heading() }.testTag(OFFLINE_HEADING_TAG), style = titleSmall(colors))
            BasicText(tileBudgetLine(state.tilesUsed), Modifier.testTag(OFFLINE_BUDGET_TAG), style = bodySmall(colors))
            state.errorMessage?.let { BasicText(it, Modifier.testTag(OFFLINE_ERROR_TAG), style = bodySmall(colors)) }
        }
        // Nothing until a read has succeeded: a failed first read must not read as "No maps downloaded yet".
        val shown = state.shown ?: return@Column
        // The areas whose size cannot be read first (the owner, 2026-12-22): they are why a download is refused.
        state.shownUnreadable.forEach { area ->
            Box(sides) {
                UnreadableAreaRowView(
                    area = area,
                    state = state,
                    colors = colors,
                    open = openRow == area.id,
                    onOpenChange = { open -> openRow = if (open) area.id else null },
                )
            }
        }
        if (shown.isEmpty() && state.shownUnreadable.isEmpty()) {
            BasicText(EMPTY_OFFLINE_MAPS_LINE, sides.padding(16.dp).testTag(JOURNAL_EMPTY_TAG), style = bodyMedium(colors))
            return@Column
        }
        shown.forEach { region ->
            Box(sides) {
                OfflineRegionRowView(
                    region = region,
                    state = state,
                    colors = colors,
                    open = openRow == region.id,
                    onOpenChange = { open -> openRow = if (open) region.id else null },
                    onOpenDetails = { openRow = null; onOpenDetails(region.id) },
                )
            }
        }
    }
}

/**
 * One area's row (`OfflineRegionRow`, `OfflineRegionRowWithDelete`): its one line (name, "Stale", radius, size, when) with the
 * dots hidden from VoiceOver; a tap opens its details; a swipe left reveals Delete and a full swipe deletes (the tracks'
 * rows, Android's two-stage swipe); a visible trash button beside it asks for the same delete, hidden while the row is open.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OfflineRegionRowView(
    region: OfflineRegionSummary,
    state: OfflineMapsState,
    colors: FrameColors,
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onOpenDetails: () -> Unit,
) {
    val parts = offlineRowParts(region, state.texts, state.nowForRows())
    val red = if (colors.dark) DELETE_RED_ON_DARK else DELETE_RED
    DeletableAreaRow(region.id, region.name, state, colors, open, onOpenChange) {
        FlowRow(
            Modifier
                .weight(1f)
                .clickable(role = Role.Button, onClickLabel = offlineDetailsLabel(region.name)) {
                    if (open) onOpenChange(false) else onOpenDetails()
                }
                .semantics { customActions = listOf(CustomAccessibilityAction(DELETE_LABEL) { state.delete(region.id); true }) }
                .testTag(offlineRowTag(region.id)),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            BasicText(parts.first(), style = bodyMedium(colors))
            if (state.isStale(region)) {
                BasicText(STALE_LABEL, Modifier.testTag(offlineRowStaleTag(region.id)), style = TextStyle(color = red, fontSize = 11.sp, fontWeight = FontWeight.Medium))
            }
            parts.drop(1).forEach { part ->
                BasicText("·", Modifier.clearAndSetSemantics {}, style = bodySmall(colors))
                BasicText(part, style = bodySmall(colors))
            }
        }
    }
}

/**
 * An area whose size cannot be read (the owner, 2026-12-22, "Show it so it can be deleted (Recommended)"): its name, else
 * "Unreadable area", over "Can't be read. Delete it to download maps again."; no size, no Stale, no details. VoiceOver reads
 * the two lines as one, with Delete as its action; the trash button reads "Delete <title>", as every row's; swipe and trash
 * as every row, with the same Undo and the same written delete.
 */
@Composable
private fun UnreadableAreaRowView(
    area: UnreadableArea,
    state: OfflineMapsState,
    colors: FrameColors,
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
) {
    val title = unreadableAreaTitle(area.name)
    DeletableAreaRow(area.id, title, state, colors, open, onOpenChange) {
        Column(
            Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) {
                    customActions = listOf(CustomAccessibilityAction(DELETE_LABEL) { state.delete(area.id); true })
                }
                .testTag(offlineRowTag(area.id)),
        ) {
            BasicText(title, style = bodyMedium(colors))
            BasicText(UNREADABLE_AREA_LINE, Modifier.testTag(offlineRowUnreadableTag(area.id)), style = bodySmall(colors))
        }
    }
}

/**
 * A row that deletes as the Journal's area rows do: a swipe left reveals Delete and a full swipe deletes; a trash button
 * beside [content] ("Delete <name>" to VoiceOver) asks for the same delete, hidden while the row is open.
 */
@Composable
private fun DeletableAreaRow(
    id: Long,
    name: String,
    state: OfflineMapsState,
    colors: FrameColors,
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    content: @Composable RowScope.() -> Unit,
) {
    val density = LocalDensity.current
    val revealPx = with(density) { REVEAL_WIDTH.toPx() }
    var widthPx by remember { mutableFloatStateOf(0f) }
    var dragPx by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val rest = if (open) -revealPx else 0f
    val currentRest by rememberUpdatedState(rest)
    val currentOpenChange by rememberUpdatedState(onOpenChange)
    val shownOffset by animateFloatAsState(if (dragging) dragPx else rest, label = "offline-row-offset")
    Box(Modifier.fillMaxWidth().onSizeChanged { widthPx = it.width.toFloat() }) {
        if (shownOffset < 0f) {
            Box(Modifier.matchParentSize().background(DELETE_RED), contentAlignment = Alignment.CenterEnd) {
                Box(
                    Modifier
                        .width(REVEAL_WIDTH)
                        .heightIn(min = MIN_TOUCH)
                        .clickable(role = Role.Button) { onOpenChange(false); state.delete(id) }
                        .testTag(offlineRowSwipeDeleteTag(id)),
                    contentAlignment = Alignment.Center,
                ) { BasicText(DELETE_LABEL, style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)) }
            }
        }
        Row(
            Modifier
                .offset { IntOffset(shownOffset.roundToInt(), 0) }
                .fillMaxWidth()
                .background(colors.page)
                .pointerInput(id) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragPx = currentRest; dragging = true },
                        onDragEnd = {
                            val end = dragPx
                            dragging = false
                            when {
                                widthPx > 0f && -end > widthPx * FULL_SWIPE_SHARE -> { currentOpenChange(false); state.delete(id) }
                                -end > revealPx / 2f -> currentOpenChange(true)
                                else -> currentOpenChange(false)
                            }
                        },
                        onDragCancel = { dragging = false },
                    ) { change, amount ->
                        change.consume()
                        dragPx = (dragPx + amount).coerceIn(-widthPx, 0f)
                    }
                }
                .heightIn(min = MIN_TOUCH)
                .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            content()
            // The trash button keeps its place while the row is open, so the line does not reflow (Android's Amendment 3).
            Box(Modifier.size(MIN_TOUCH), contentAlignment = Alignment.Center) {
                if (!open) {
                    Box(
                        Modifier
                            .size(MIN_TOUCH)
                            .clickable(role = Role.Button) { state.delete(id) }
                            .semantics { contentDescription = offlineDeleteLabel(name) }
                            .testTag(offlineRowDeleteTag(id)),
                        contentAlignment = Alignment.Center,
                    ) { TrashGlyph(colors.onChromeVariant) }
                }
            }
        }
    }
}

/** A bin: a lid, a body narrowing to its foot, two ribs; on a 24-unit grid (Material's Delete's shape). */
@Composable
private fun TrashGlyph(color: Color) {
    Canvas(Modifier.size(24.dp)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.8f * u, cap = StrokeCap.Round)
        drawLine(color, Offset(4f * u, 6f * u), Offset(20f * u, 6f * u), 1.8f * u, StrokeCap.Round)
        drawLine(color, Offset(9.5f * u, 3.5f * u), Offset(14.5f * u, 3.5f * u), 1.8f * u, StrokeCap.Round)
        val body = androidx.compose.ui.graphics.Path().apply {
            moveTo(6f * u, 6f * u); lineTo(7.2f * u, 20.5f * u); lineTo(16.8f * u, 20.5f * u); lineTo(18f * u, 6f * u)
        }
        drawPath(body, color, style = stroke)
        drawLine(color, Offset(10f * u, 10f * u), Offset(10f * u, 17f * u), 1.6f * u, StrokeCap.Round)
        drawLine(color, Offset(14f * u, 10f * u), Offset(14f * u, 17f * u), 1.6f * u, StrokeCap.Round)
    }
}

/**
 * An area's details in the frame's sheet (`OfflineRegionDetails`, `RecordDetailsContent.kt:248-264`, map tiles only): its
 * name with "Stale" beside it when stale, then Radius, Centre, Tiles, Size, Downloaded, each read as one item by VoiceOver.
 */
@Composable
fun OfflineRegionDetailsContent(region: OfflineRegionSummary, state: OfflineMapsState, colors: FrameColors) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(region.name, Modifier.weight(1f, fill = false).semantics { heading() }.testTag(OFFLINE_SHEET_TITLE_TAG), style = titleLarge(colors))
            if (state.isStale(region)) {
                BasicText(STALE_LABEL, style = TextStyle(color = if (colors.dark) DELETE_RED_ON_DARK else DELETE_RED, fontSize = 12.sp, fontWeight = FontWeight.Medium))
            }
        }
        offlineDetailsFields(region, state.texts, state.nowForRows()).forEach { (label, value) ->
            Row(
                Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.testTag(offlineSheetFieldTag(label)),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                BasicText(label, Modifier.width(112.dp), style = labelLarge(colors))
                BasicText(value, Modifier.weight(1f), style = bodyMedium(colors))
            }
        }
    }
}

const val OFFLINE_SHEET_TITLE_TAG = "journal.offline.sheet.title"
fun offlineSheetFieldTag(label: String) = "journal.offline.sheet.$label"
