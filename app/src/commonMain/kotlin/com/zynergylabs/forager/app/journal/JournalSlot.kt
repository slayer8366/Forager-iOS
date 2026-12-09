package com.zynergylabs.forager.app.journal

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.zynergylabs.forager.app.frame.FrameSheet
import com.zynergylabs.forager.app.frame.FrameSheetHeights
import com.zynergylabs.forager.app.frame.MapScreenState
import com.zynergylabs.forager.app.frame.frameColors

const val JOURNAL_SHEET_TAG = "journal.sheet"

/** The frame's Journal slot over [state] (part 2's seam 1.3): the page, and a row's tap opening its sheet. */
fun journalSlot(state: JournalState, frame: MapScreenState, probe: (() -> String)? = null): @Composable (PaddingValues) -> Unit = { padding ->
    JournalPage(state, frameColors(), padding, probe) { id -> openTrackDetails(state, frame, id) }
}

/**
 * A track's sheet at the frame's two heights, opening at half (-338 Q5 "Two heights, iPhone rule"). It reads the track from
 * [state] each time it draws, so a rename shows at once; a track that leaves the list (its delete pending or written)
 * closes it, as Android's sheet closes when its record leaves the list it reads.
 */
fun openTrackDetails(state: JournalState, frame: MapScreenState, trackId: String) {
    frame.sheet.show(
        FrameSheet(heights = FrameSheetHeights.HALF_AND_FULL) {
            val track = state.track(trackId)
            if (track == null || trackId in state.hidden) {
                LaunchedEffect(Unit) { dismiss() }
            } else {
                TrackDetailsContent(track, state, frameColors()) { dismiss() }
            }
        },
    )
}
