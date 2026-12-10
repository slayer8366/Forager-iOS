package com.zynergylabs.forager.app.record

/** How many of the 15 s track polls in a row must fail, with no track ever read, before the way back says so (S4). */
const val TRACK_NOT_READ_AFTER_FAILED_POLLS = 3

/**
 * The way back's track reads for the running recording (review S4; the owner's ruling of 2026-12-10, "\"Unable to calculate
 * route\", on both phones"): [failedInRow] failed reads since the last good one, and whether any read of this recording's
 * track has worked yet.
 *
 * [trackNotRead] holds once [TRACK_NOT_READ_AFTER_FAILED_POLLS] reads in a row have failed and none ever worked: the card
 * shows [RecordWords.ROUTE_UNAVAILABLE] in place of the dash, and Return's VoiceOver label says the same in place of the
 * waiting words. A read that works clears it; after one has worked, a failed read keeps the last track, as Android does.
 *
 * A stand-in, kept to this one rule so it can be replaced by Forager :shared's `TrackReadStatus` (with
 * `RouteWithheldReason.TRACK_NOT_READ`, being added for Android) at the next pin move.
 */
data class TrackReadStatus(val failedInRow: Int = 0, val anyRead: Boolean = false) {
    val trackNotRead: Boolean get() = !anyRead && failedInRow >= TRACK_NOT_READ_AFTER_FAILED_POLLS

    fun readFailed() = copy(failedInRow = failedInRow + 1)

    fun readWorked() = TrackReadStatus(failedInRow = 0, anyRead = true)
}
