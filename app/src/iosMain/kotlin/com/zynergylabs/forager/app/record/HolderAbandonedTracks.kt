package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.data.ForagerDatabaseHolder

/**
 * W5's [AbandonedTracks] over the process's one sweep (RECORD -346, -348: [ForagerDatabaseHolder.sweptOnce], the one the
 * Journal reads after): the tracks a killed earlier process left open, ended at their last stored point, never one started in
 * this process and never the one the return watch is for. The count is of the tracks that sweep ended, whoever ran it first;
 * a sweep that failed reports none, so W5 is said only for a track that was in fact ended.
 */
class HolderAbandonedTracks(private val holder: ForagerDatabaseHolder) : AbandonedTracks {
    override suspend fun endLeftOpen(): Int {
        val sweep = holder.sweptOnce().getOrNull() ?: return 0
        return sweep.ended.size + sweep.endedWithNoStoredPoint.size
    }
}
