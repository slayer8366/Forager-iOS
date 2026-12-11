package com.zynergylabs.forager.app.record

/**
 * How many reads of the recording's track must fail in a row, with none ever succeeding, before the way back is said to be
 * unavailable (the owner, 2026-12-10: "\"Unable to calculate route\", on both phones"; the planner: "three polls").
 */
const val TRACK_READ_FAILURES_BEFORE_UNAVAILABLE = 3

/**
 * Whether the recording's track can be read for the way back, from the outcome of each read: the same shape, names and rule as
 * Android's coming `:shared` `TrackReadStatus` (Forager `stop-end-route` c5d4fb5c3, `TrackReadStatus.kt:20-30`), so this
 * file can be deleted for it at the next pin move.
 *
 * - [routeUnavailable] once [TRACK_READ_FAILURES_BEFORE_UNAVAILABLE] reads in a row have failed and none has ever succeeded:
 *   the card shows [RecordWords.ROUTE_UNAVAILABLE] in place of the dash, and Return's VoiceOver label says the same in place
 *   of the waiting words.
 * - A successful read ends it, and from then on failed reads change nothing: the last track read carries on.
 * - Only a read that finds the track is a success; a read that finds no track is neither (the poller's rule,
 *   `TrackRecordingPoller.kt:121-131` there).
 */
data class TrackReadStatus(val everRead: Boolean, val failuresInARow: Int) {
    val routeUnavailable: Boolean get() = !everRead && failuresInARow >= TRACK_READ_FAILURES_BEFORE_UNAVAILABLE

    fun afterRead(): TrackReadStatus = TrackReadStatus(everRead = true, failuresInARow = 0)

    fun afterFailedRead(): TrackReadStatus = copy(failuresInARow = failuresInARow + 1)

    companion object {
        val START = TrackReadStatus(everRead = false, failuresInARow = 0)
    }
}

/**
 * Which failed reads in a row are logged, as Android's poller (`TrackRecordingPoller.kt:165-173` there): the first, the
 * third (when the words show), then every [FAILED_READ_LOG_EVERY]th, about every 5 minutes at the 15 s poll.
 */
internal fun shouldLogFailedRead(failuresInARow: Int): Boolean =
    failuresInARow == 1 || failuresInARow == TRACK_READ_FAILURES_BEFORE_UNAVAILABLE || failuresInARow % FAILED_READ_LOG_EVERY == 0

internal const val FAILED_READ_LOG_EVERY = 20
