package com.zynergylabs.forager.app.journal

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zynergylabs.forager.app.domain.ComputeTrackStatisticsUseCase
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.frame.FrameColors
import com.zynergylabs.forager.app.frame.MIN_TOUCH

const val SHEET_TITLE_TAG = "journal.sheet.title"
const val SHEET_SHARE_TAG = "journal.sheet.share"
const val SHEET_RENAME_TAG = "journal.sheet.rename"
const val SHEET_DELETE_TAG = "journal.sheet.delete"
const val SHEET_FOLD_TAG = "journal.sheet.fold"
fun sheetTileTag(label: String) = "journal.sheet.tile.$label"

/**
 * A track's details in the frame's two-height sheet (-338 Q5, Q6, Q7): Android's `TrackDetails` in Android's order, the
 * small map in the drawing's place: title ("Imported" beside an import), the map, the five tiles, the height profile,
 * Started, Ended, the note, the "Details" fold (Points, With height), then Rename, Share and Delete as this build has them
 * (no Delete while it records). Its content scrolls. "Waypoints on this track" is not drawn: the iPhone's recording drops no
 * waypoint, and the Journal reads none (pre-build section 2).
 */
@Composable
fun TrackDetailsContent(track: Track, state: JournalState, colors: FrameColors, onDeleted: () -> Unit) {
    val texts = state.texts
    val stats = ComputeTrackStatisticsUseCase()(track.points)
    val stamp = { millis: Long -> texts.dateTime(millis) }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            val imported = track.importedAtEpochMillis != null
            BasicText(
                trackTitle(track, texts),
                Modifier.weight(1f, fill = false).semantics { heading() }.testTag(SHEET_TITLE_TAG),
                style = titleLarge(colors),
                maxLines = if (imported) 1 else Int.MAX_VALUE,
                overflow = TextOverflow.Ellipsis,
            )
            if (imported) BasicText(IMPORTED_LABEL, style = labelLarge(colors), maxLines = 1, softWrap = false)
        }
        TrackSheetMap(track.points, colors)
        Tiles(trackSheetTiles(track, stats, texts), colors)
        ProfileView(trackProfile(track), texts, colors)
        val noTimes = track.importedWithoutTimes
        Field("Started", if (noTimes) NO_TIMES_IN_FILE else stamp(track.startedAtEpochMillis), colors)
        Field("Ended", if (noTimes) NO_TIMES_IN_FILE else track.endedAtEpochMillis?.let(stamp) ?: STILL_RECORDING, colors)
        track.importedAtEpochMillis?.let { Field(IMPORTED_LABEL, stamp(it), colors) }
        setAsideNote(track)?.let { BasicText(it, style = bodySmall(colors)) }
        DetailsFold(state, colors) {
            Field("Points", track.points.size.toString(), colors)
            Field("With height", heightsRecordedLabel(stats.pointsWithAltitude, stats.totalPoints), colors)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.canRename()) ActionButton(RENAME_LABEL, colors.primary, colors, SHEET_RENAME_TAG) { state.rename(track.id) }
            if (state.canShare()) ActionButton(SHARE_LABEL, colors.primary, colors, SHEET_SHARE_TAG) { state.share(track.id) }
            if (state.canDelete(track)) {
                ActionButton(DELETE_LABEL, if (colors.dark) DELETE_RED_ON_DARK else DELETE_RED, colors, SHEET_DELETE_TAG) {
                    state.delete(track.id)
                    onDeleted()
                }
            }
        }
    }
}

@Composable
private fun Tiles(tiles: List<Pair<String, String>>, colors: FrameColors) {
    // Three to a row, two at large text sizes (the review's S13), so a value such as "2 h 10 min" is not squeezed; each
    // tile grows with its text, never clipped.
    val perRow = if (LocalDensity.current.fontScale >= 1.3f) 2 else 3
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tiles.chunked(perRow).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (label, value) ->
                    Column(
                        Modifier
                            .weight(1f)
                            .border(1.dp, colors.hairline.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                            .semantics(mergeDescendants = true) {}
                            .testTag(sheetTileTag(label)),
                    ) {
                        BasicText(label, style = bodySmall(colors))
                        BasicText(value, style = TextStyle(color = colors.onPage, fontSize = 16.sp))
                    }
                }
                repeat(perRow - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

/** One labelled value, read as one item by VoiceOver (Android's `DetailField`). */
@Composable
private fun Field(label: String, value: String, colors: FrameColors) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        BasicText(label, Modifier.width(112.dp), style = labelLarge(colors))
        BasicText(value, Modifier.weight(1f), style = bodyMedium(colors))
    }
}

/** Android's "Details" fold, closed at first; whether it is open is kept for every sheet in the process ([JournalState.detailsOpen]). */
@Composable
private fun DetailsFold(state: JournalState, colors: FrameColors, content: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = MIN_TOUCH)
            .clickable(role = Role.Button, onClickLabel = if (state.detailsOpen) "Hide details" else "Show details") {
                state.detailsOpen = !state.detailsOpen
            }
            .testTag(SHEET_FOLD_TAG),
        verticalAlignment = Alignment.CenterVertically,
    ) { BasicText("Details", style = titleSmall(colors)) }
    if (state.detailsOpen) content()
}

@Composable
private fun ActionButton(label: String, colour: Color, colors: FrameColors, tag: String, onClick: () -> Unit) {
    Box(
        Modifier
            .heightIn(min = MIN_TOUCH)
            .border(1.dp, colors.hairline, RoundedCornerShape(24.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) { BasicText(label, style = TextStyle(color = colour, fontSize = 14.sp)) }
}

/**
 * The height profile (Android's `EntryHeightProfile`): the line, "Start" and the length under it. Its highest and lowest
 * labels are Android's sea-level heights; the iPhone has no sea-level converter (RECORD -348, "No heights for now"), so
 * they are left blank, as Android leaves them on a phone that cannot convert, never the raw height.
 */
@Composable
private fun ProfileView(profile: TrackProfile, texts: JournalTexts, colors: FrameColors) {
    when (profile) {
        is TrackProfile.TooFewHeights -> BasicText(PROFILE_TOO_FEW_HEIGHTS_LINE, style = bodySmall(colors))
        is TrackProfile.Drawn -> {
            val length = formatDistanceMeters(profile.lengthMeters, texts.unit, texts.decimalSeparator)
            val line = colors.primary
            val base = colors.hairline
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                BasicText(PROFILE_TITLE, style = titleSmall(colors))
                Row(Modifier.fillMaxWidth().height(96.dp)) {
                    Box(Modifier.width(64.dp).fillMaxHeight())
                    Canvas(Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = "Height profile: over $length" }) {
                        val span = (profile.highestMeters - profile.lowestMeters).takeIf { it > 0.0 } ?: 1.0
                        val lengthMeters = profile.lengthMeters.takeIf { it > 0.0 } ?: 1.0
                        drawLine(base, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
                        profile.segments.forEach { segment ->
                            val path = Path()
                            segment.forEachIndexed { index, sample ->
                                val x = (sample.distanceMeters / lengthMeters * size.width).toFloat()
                                val y = (size.height - (sample.altitudeMeters - profile.lowestMeters) / span * size.height).toFloat()
                                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            drawPath(path, line, style = Stroke(width = 2.dp.toPx()))
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(start = 64.dp)) {
                    BasicText(PROFILE_START_LABEL, Modifier.weight(1f), style = bodySmall(colors))
                    BasicText(length, style = bodySmall(colors))
                }
            }
        }
    }
}
