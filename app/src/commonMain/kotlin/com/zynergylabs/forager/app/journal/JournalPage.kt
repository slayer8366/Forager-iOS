package com.zynergylabs.forager.app.journal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zynergylabs.forager.app.frame.FrameColors
import com.zynergylabs.forager.app.frame.MIN_TOUCH

const val JOURNAL_TAG = "journal"
const val JOURNAL_EMPTY_TAG = "journal.empty"
const val JOURNAL_ERROR_TAG = "journal.error"
fun journalPartTag(part: JournalPart) = "journal.part.${part.name.lowercase()}"

/**
 * The Journal tab's content, under the frame's "Journal" title (part 2's seam; -338 Q1 "Tracks + offline maps"; RECORD
 * -348 "Segmented control"): the two-part control, then the chosen part. The list is read each time the page is shown, and
 * while it is shown on each recording start and each stored end.
 * Which part is chosen lives in [JournalState], so it survives a tab change.
 */
@Composable
fun JournalPage(
    state: JournalState,
    colors: FrameColors,
    padding: PaddingValues,
    probe: (() -> String)? = null,
    onOpenOfflineDetails: (Long) -> Unit = {},
    onOpenDetails: (String) -> Unit,
) {
    // Read on each showing, then again whenever a recording starts or its end is stored until the page leaves (the
    // follow-up's recording item; Android's TrackEnds).
    LaunchedEffect(Unit) {
        state.load()
        state.followRecording()
    }
    val direction = LocalLayoutDirection.current
    val sides = Modifier.padding(start = padding.calculateStartPadding(direction), end = padding.calculateEndPadding(direction))
    Column(Modifier.fillMaxSize().testTag(JOURNAL_TAG)) {
        // Test mode only: what a UI test cannot read from the screen, as the frame's own probe does. Takes no touch.
        if (probe != null) {
            val rows = state.shown
            val label = probe() + ";rows=${rows?.size ?: -1};hidden=${state.hidden.size}" +
                ";order=${rows?.joinToString(",") { it.id }.orEmpty()};part=${state.part.name};unit=${state.texts.unit.name};fontScale=${LocalDensity.current.fontScale}" +
                rows.orEmpty().joinToString("") { ";title.${it.id}=${trackTitle(it, state.texts)};line.${it.id}=${trackSubtitle(it, state.texts)}" } +
                (state.offline?.state?.let { offlineProbe(it) } ?: "")
            Box(Modifier.size(1.dp).semantics { contentDescription = label }.testTag("journal.probe"))
        }
        JournalSegments(state.part, colors, sides.padding(horizontal = 16.dp, vertical = 4.dp)) { state.part = it }
        when (state.part) {
            JournalPart.TRACKS -> TrackList(state, colors, padding, sides, onOpenDetails)
            JournalPart.OFFLINE_MAPS -> state.offline?.let { OfflineMapsPart(it, colors, padding, sides, onOpenOfflineDetails) }
                ?: EmptyLine(EMPTY_OFFLINE_MAPS_LINE, colors, sides)
        }
    }
}

/** iPhone's segmented control in Forager's colours: two equal segments, the chosen one raised on a page-coloured pill. */
@Composable
private fun JournalSegments(part: JournalPart, colors: FrameColors, modifier: Modifier, onChoose: (JournalPart) -> Unit) {
    val outer = RoundedCornerShape(10.dp)
    val inner = RoundedCornerShape(8.dp)
    // Its height follows its words (the review's S13): at least 48 pt, taller at large text sizes.
    Row(
        modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .heightIn(min = MIN_TOUCH)
            .clip(outer)
            .background(colors.onPage.copy(alpha = 0.08f))
            .padding(3.dp),
    ) {
        JournalPart.entries.forEach { each ->
            val chosen = each == part
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(inner)
                    .then(if (chosen) Modifier.background(colors.page).border(1.dp, colors.hairline.copy(alpha = 0.25f), inner) else Modifier)
                    .clickable(role = Role.Tab) { onChoose(each) }
                    .semantics { role = Role.Tab; selected = chosen }
                    .testTag(journalPartTag(each)),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    if (each == JournalPart.TRACKS) TRACKS_PART else OFFLINE_MAPS_PART,
                    Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    style = TextStyle(
                        color = colors.onPage,
                        fontSize = 14.sp,
                        fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                    ),
                )
            }
        }
    }
}

@Composable
private fun TrackList(state: JournalState, colors: FrameColors, padding: PaddingValues, sides: Modifier, onOpenDetails: (String) -> Unit) {
    val shown = state.shown
    // Nothing until a read has succeeded: a failed first read must not read as "No recorded tracks yet".
    if (shown == null) return
    var openRow by remember { mutableStateOf<String?>(null) }
    var menuFor by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize()) {
        state.errorMessage?.let { message ->
            BasicText(
                message,
                sides.padding(horizontal = 16.dp, vertical = 4.dp).testTag(JOURNAL_ERROR_TAG),
                style = TextStyle(color = if (colors.dark) DELETE_RED_ON_DARK else DELETE_RED, fontSize = 12.sp),
            )
        }
        if (shown.isEmpty()) {
            EmptyLine(EMPTY_TRACKS_LINE, colors, sides)
            return@Column
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = padding.calculateBottomPadding() + 8.dp),
        ) {
            items(shown, key = { it.id }) { track ->
                Box(sides) {
                    TrackRowView(
                        track = track,
                        state = state,
                        colors = colors,
                        open = openRow == track.id,
                        onOpenChange = { open -> openRow = if (open) track.id else null },
                        onOpenDetails = { openRow = null; onOpenDetails(track.id) },
                        onLongPress = { openRow = null; if (trackMenuItems(track, state).isNotEmpty()) menuFor = track.id },
                    )
                    if (menuFor == track.id) TrackRowMenu(track, state, colors) { menuFor = null }
                }
            }
        }
    }
}

@Composable
private fun EmptyLine(text: String, colors: FrameColors, sides: Modifier) {
    BasicText(text, sides.padding(16.dp).testTag(JOURNAL_EMPTY_TAG), style = bodyMedium(colors))
}

/** Test mode only: the Offline maps list as the probe line carries it (its rows, each row's line, Stale, the budget, a failure). */
private fun offlineProbe(state: OfflineMapsState): String {
    val rows = state.shown
    return ";offline.rows=${rows?.joinToString(",") { it.id.toString() } ?: "none"};offline.budget=${tileBudgetLine(state.tilesUsed)}" +
        ";offline.error=${state.errorMessage ?: "none"}" +
        // The unreadable areas' rows (the owner, 2026-12-22): their ids, and each one's title and line.
        ";offline.unreadable=${state.shownUnreadable.joinToString(",") { it.id.toString() }.ifEmpty { "none" }}" +
        state.shownUnreadable.joinToString("") { ";offline.unreadable.${it.id}=${unreadableAreaTitle(it.name)} · $UNREADABLE_AREA_LINE" } +
        rows.orEmpty().joinToString("") { region ->
            ";offline.line.${region.id}=${offlineRowParts(region, state.texts, state.nowForRows()).joinToString(" · ")}" +
                ";offline.stale.${region.id}=${if (state.isStale(region)) 1 else 0}"
        }
}
