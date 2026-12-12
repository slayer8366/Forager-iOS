package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.data.ForagerDatabaseHolder

/**
 * W5's [AbandonedTracks] over the process's one sweep (RECORD -346, -348: [ForagerDatabaseHolder.sweptOnce], the one the
 * Journal reads after): the tracks a killed earlier process left open, ended at their last stored point, never one started in
 * this process and never the one the return watch is for. The ids of the tracks that sweep ended, whoever ran it first; a
 * sweep that failed is a failure (review S7), tried again by the next caller as the holder does, never "none ended".
 */
class HolderAbandonedTracks(private val holder: ForagerDatabaseHolder) : AbandonedTracks {
    override suspend fun endLeftOpen(): Result<List<String>> =
        holder.sweptOnce().map { sweep -> (sweep.ended + sweep.endedWithNoStoredPoint).map { it.trackId } }
}
