package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.data.ForagerDatabaseHolder
import com.zynergylabs.forager.app.frame.FrameShare
import com.zynergylabs.forager.app.frame.FrameShareResult
import com.zynergylabs.forager.app.frame.MapScreenState
import com.zynergylabs.forager.app.frame.MemoryClusterPlacementStore
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.emptyFlow
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertSame

/**
 * N3 of the 2026-12-14 review: the app's own Journal (installJournal outside test mode, [productJournalState]) shares through
 * the guard around the frame's seam and removes files through the guard's remover. Every other test builds its own chain,
 * so without this one the guard could be dropped from the app with every test green.
 */
class JournalShareWiringTest {
    @Test
    fun theAppsJournalSharesThroughTheGuardAndRemovesThroughItsRemover() {
        val seam = object : FrameShare {
            override fun shareFile(path: String, onFinished: (FrameShareResult) -> Unit) = Unit
        }
        val frame = MapScreenState(MemoryClusterPlacementStore(), { 0L }, 0L, share = seam)
        val holder = ForagerDatabaseHolder(open = { error("the database is not opened in this test") }, processStartedAtEpochMillis = 0L, watchedTrackId = { null })
        val scope = MainScope()
        try {
            val state = productJournalState(frame, holder, IosJournalTexts(), scope, emptyFlow())
            val guard = assertIs<JournalShareGuard>(state.share, "the app's Journal does not share through the guard")
            assertSame(seam, guard.wrapped, "the guard does not wrap the frame's seam")
            assertSame(guard.remover, state.remover, "the app's Journal does not remove files through the guard's remover")
        } finally {
            scope.cancel()
        }
    }
}
