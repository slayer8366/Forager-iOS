package com.zynergylabs.forager.app.journal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.frame.FrameColors
import com.zynergylabs.forager.app.frame.MIN_TOUCH

const val TRACK_MENU_TAG = "journal.menu"
fun trackMenuItemTag(label: String) = "journal.menu.${label.lowercase()}"

/**
 * The long-press menu (-338 Q3 "Both"; -339's items "Share", "Rename", "Delete"): drawn by the Journal under the row, at
 * the right, since a Compose row cannot carry iPhone's own context menu (the pre-build's recorded departure: no lifted
 * preview). A tap outside it, or a choice, closes it. Only the actions this track has are listed; with none, no menu opens.
 */
@Composable
fun TrackRowMenu(track: Track, state: JournalState, colors: FrameColors, onClose: () -> Unit) {
    val items = trackMenuItems(track, state)
    if (items.isEmpty()) return
    val shape = RoundedCornerShape(12.dp)
    Popup(
        alignment = Alignment.TopEnd,
        offset = IntOffset(0, 0),
        onDismissRequest = onClose,
        properties = PopupProperties(focusable = true),
    ) {
        Column(
            Modifier
                .padding(end = 16.dp, top = 52.dp)
                .width(220.dp)
                .clip(shape)
                .background(colors.chrome)
                .border(1.dp, colors.hairline, shape)
                .semantics { isTraversalGroup = true }
                .testTag(TRACK_MENU_TAG),
        ) {
            items.forEach { (label, action) ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = MIN_TOUCH)
                        .clickable(role = Role.Button) { onClose(); action() }
                        .padding(horizontal = 16.dp)
                        .testTag(trackMenuItemTag(label)),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    val colour = if (label == DELETE_LABEL) DELETE_RED else colors.onChrome
                    BasicText(label, style = TextStyle(color = colour, fontSize = 16.sp))
                }
            }
        }
    }
}

/** The menu's items for [track], in -339's order: Share, Rename, Delete (no Delete while it records). */
fun trackMenuItems(track: Track, state: JournalState): List<Pair<String, () -> Unit>> = buildList {
    if (state.canShare()) add(SHARE_LABEL to { state.share(track.id) })
    if (state.canRename()) add(RENAME_LABEL to { state.rename(track.id) })
    if (state.canDelete(track)) add(DELETE_LABEL to { state.delete(track.id) })
}
