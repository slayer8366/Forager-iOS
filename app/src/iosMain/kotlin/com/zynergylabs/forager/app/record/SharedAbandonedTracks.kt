package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.domain.AbandonedTrackSweepOnce
import com.zynergylabs.forager.app.domain.EndAbandonedTracksUseCase
import com.zynergylabs.forager.app.domain.ErrorLog
import com.zynergylabs.forager.app.domain.ReturnWatch
import com.zynergylabs.forager.app.domain.TrackRepository

/**
 * W5's [AbandonedTracks] over the shared sweep (RECORD -313, "Move it to :shared (Recommended)"; Forager RECORD -2299, pinned
 * at Forager pre-main 0e04af825): once per process, the tracks left open by an earlier process are ended at their last
 * stored point (an empty one at its own start), never one started in this process ([processStartedAtEpochMillis] is the
 * cut-off) and never the one [returnWatch] is for. The count is of tracks it ended; a sweep that failed or already ran
 * reports none, so W5 is said only for a track that was in fact ended.
 */
class SharedAbandonedTracks(
    tracks: TrackRepository,
    returnWatch: ReturnWatch,
    processStartedAtEpochMillis: Long,
) : AbandonedTracks {
    private val once = AbandonedTrackSweepOnce(
        EndAbandonedTracksUseCase(
            trackRepository = tracks,
            watchedTrackId = { returnWatch.state.value.trackId },
            errorLog = ErrorLog { tag, message, error -> println("$tag: $message ($error)") },
        ),
        processStartedAtEpochMillis,
        onSwept = { println("SharedAbandonedTracks: ended ${it.ended.size}, ended with no stored point ${it.endedWithNoStoredPoint.size}, failed ${it.failed}") },
    )

    override suspend fun endLeftOpen(): Int {
        val sweep = once.runOnce()?.getOrNull() ?: return 0
        return sweep.ended.size + sweep.endedWithNoStoredPoint.size
    }
}
