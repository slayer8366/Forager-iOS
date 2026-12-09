@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.zynergylabs.forager.app.data

import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

/**
 * The process's one database and one sweep (RECORD -348, Q-J6): every caller gets the same repositories, opened once; the
 * sweep runs once and every caller gets its result, a track left open before the process started is ended by it, and one
 * started after is not. On the simulator, in a temporary folder; synthetic coordinates.
 */
class ForagerDatabaseHolderTest {
    private fun folder(name: String): String {
        val path = NSTemporaryDirectory().trimEnd('/') + "/journal-holder-test/" + name
        NSFileManager.defaultManager.removeItemAtPath(path, null)
        return path
    }

    @Test
    fun theDatabaseIsOpenedOnceAndTheSweepRunsOnceForEveryCaller() = runTest {
        val path = folder("once") + "/forager.db"
        var opens = 0
        val start = 1_800_000_000_000L
        val holder = ForagerDatabaseHolder(
            open = { opens++; ForagerRepositories.open(path) },
            processStartedAtEpochMillis = start,
            watchedTrackId = { null },
        )
        val repositories = holder.repositories()
        try {
            assertSame(repositories, holder.repositories())
            assertEquals(1, opens)
            val tracks = repositories.tracks
            tracks.create(Track("left", null, start - 3_600_000L, null, emptyList())).getOrThrow()
            tracks.appendPoints("left", listOf(TrackPoint(0.001, 0.001, null, 5f, start - 3_000_000L))).getOrThrow()
            tracks.create(Track("now", null, start + 1_000L, null, emptyList())).getOrThrow()
            val first = async { holder.sweptOnce() }
            val second = async { holder.sweptOnce() }
            val a = first.await().getOrThrow()
            val b = second.await().getOrThrow()
            assertSame(a, b, "both callers get the one sweep's result")
            assertEquals(listOf("left"), a.ended.map { it.trackId })
            assertEquals(start - 3_000_000L, tracks.getById("left").getOrThrow()?.endedAtEpochMillis)
            assertNull(tracks.getById("now").getOrThrow()?.endedAtEpochMillis, "a track started in this process is not ended")
            assertSame(a, holder.sweptOnce().getOrThrow(), "a later call gets the same result, not a second sweep")
        } finally {
            repositories.close()
        }
    }
}
