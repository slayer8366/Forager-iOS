package com.zynergylabs.forager.app.journal

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.offset
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.frame.FrameColors
import com.zynergylabs.forager.app.frame.MIN_TOUCH
import kotlin.math.roundToInt

/** Tags the UI tests find the row's parts by. */
fun trackRowTag(id: String) = "journal.track.$id"
fun trackRowShareTag(id: String) = "journal.track.$id.share"
fun trackRowDeleteTag(id: String) = "journal.track.$id.delete"

/** The revealed Delete's width; a swipe past [FULL_SWIPE_SHARE] of the row's width deletes at once. */
private val REVEAL_WIDTH = 88.dp
private const val FULL_SWIPE_SHARE = 0.6f

/**
 * One track's row (Android's `TrackExportRow`; pre-build section 2): the 40 pt drawing, the title, the second line, a Share
 * button; a tap opens the sheet; a long press opens the menu (-338 Q3 "Both"); a swipe left on a finished track reveals
 * Delete and a full swipe deletes (-245); VoiceOver gets the same actions as custom actions on the row. Each action shows
 * only where it is available ([JournalState.canShare], [JournalState.canRename], [JournalState.canDelete]).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackRowView(
    track: Track,
    state: JournalState,
    colors: FrameColors,
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onOpenDetails: () -> Unit,
    onLongPress: () -> Unit,
) {
    val density = LocalDensity.current
    val revealPx = with(density) { REVEAL_WIDTH.toPx() }
    var widthPx by remember { mutableFloatStateOf(0f) }
    var dragPx by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val deletable = state.canDelete(track)
    val rest = if (open && deletable) -revealPx else 0f
    // Read inside the drag's handlers, which are set up once per row: the current rest, not the first one.
    val currentRest by rememberUpdatedState(rest)
    val currentOpenChange by rememberUpdatedState(onOpenChange)
    val shown by animateFloatAsState(if (dragging) dragPx else rest, label = "journal-row-offset")
    val title = trackTitle(track, state.texts)
    val actions = buildList {
        if (state.canShare()) add(CustomAccessibilityAction(SHARE_LABEL) { state.share(track.id); true })
        if (state.canRename()) add(CustomAccessibilityAction(RENAME_LABEL) { state.rename(track.id); true })
        if (deletable) add(CustomAccessibilityAction(DELETE_LABEL) { state.delete(track.id); true })
    }
    Box(Modifier.fillMaxWidth().onSizeChanged { widthPx = it.width.toFloat() }) {
        if (deletable && (shown < 0f)) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(DELETE_RED),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Box(
                    Modifier
                        .width(REVEAL_WIDTH)
                        .heightIn(min = MIN_TOUCH)
                        .clickable(role = Role.Button) { onOpenChange(false); state.delete(track.id) }
                        .testTag(trackRowDeleteTag(track.id)),
                    contentAlignment = Alignment.Center,
                ) { BasicText(DELETE_LABEL, style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)) }
            }
        }
        Row(
            Modifier
                .offset { IntOffset(shown.roundToInt(), 0) }
                .fillMaxWidth()
                .background(colors.page)
                .then(
                    if (deletable) {
                        Modifier.pointerInput(track.id) {
                            detectHorizontalDragGestures(
                                onDragStart = { dragPx = currentRest; dragging = true },
                                onDragEnd = {
                                    val end = dragPx
                                    dragging = false
                                    when {
                                        widthPx > 0f && -end > widthPx * FULL_SWIPE_SHARE -> { currentOpenChange(false); state.delete(track.id) }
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
                    } else {
                        Modifier
                    },
                )
                .combinedClickable(
                    onLongClick = onLongPress,
                    onClick = { if (open) onOpenChange(false) else onOpenDetails() },
                )
                .semantics { if (actions.isNotEmpty()) customActions = actions }
                .heightIn(min = MIN_TOUCH)
                .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                .testTag(trackRowTag(track.id)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TrackThumbnail(track.points, trackColour(colors), Modifier.size(40.dp))
            if (track.points.size < 2) Box(Modifier.size(40.dp))
            Column(Modifier.weight(1f)) {
                BasicText(title, style = bodyLarge(colors), maxLines = 2, overflow = TextOverflow.Ellipsis)
                BasicText(trackSubtitle(track, state.texts), style = bodySmall(colors))
            }
            if (state.canShare()) {
                Box(
                    Modifier
                        .size(MIN_TOUCH)
                        .clickable(role = Role.Button) { state.share(track.id) }
                        .semantics { contentDescription = shareTrackLabel(track, state.texts) }
                        .testTag(trackRowShareTag(track.id)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (state.sharing == track.id) Spinner(colors.onChromeVariant) else ShareGlyph(colors.primary)
                }
            }
        }
    }
}
